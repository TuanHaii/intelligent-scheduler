package com.example.intelligent_scheduler.application.schedule.service.impl;


import com.example.intelligent_scheduler.application.schedule.dto.ScheduleRequest;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleResponse;
import com.example.intelligent_scheduler.application.schedule.dto.ScheduleUpdateRequest;
import com.example.intelligent_scheduler.application.schedule.dto.TimeSlot;
import com.example.intelligent_scheduler.application.schedule.mapper.ScheduleMapper;

import com.example.intelligent_scheduler.application.schedule.service.ScheduleService;
import com.example.intelligent_scheduler.domain.entity.Schedule;
import com.example.intelligent_scheduler.domain.entity.Task;
import com.example.intelligent_scheduler.domain.entity.User;
import com.example.intelligent_scheduler.domain.enums.ScheduleStatus;
import com.example.intelligent_scheduler.domain.enums.ScheduleType;
import com.example.intelligent_scheduler.domain.enums.TaskStatus;
import com.example.intelligent_scheduler.domain.event.ScheduleCreatedEvent;
import com.example.intelligent_scheduler.infrastructure.repository.ScheduleRepository;
import com.example.intelligent_scheduler.infrastructure.repository.TaskRepository;
import com.example.intelligent_scheduler.infrastructure.repository.UserRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {
    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ScheduleMapper scheduleMapper;
    private final ApplicationEventPublisher publisher;
    // phuong thuc tao 1 lich moi cho user
    @Override
    @Transactional
    public ScheduleResponse createSchedule(UUID userId, ScheduleRequest request) {
        System.out.println("====== TITLE TỪ REQUEST: " + request.title() + " ======");
        //1. validate logic thoi gian co ban: bat dau phai dien ra truoc ket thuc
        if (request.startTime().isAfter(request.endTime())) {
            throw new IllegalArgumentException("Thời gian bắt đầu phải trước thời gian kết thúc");
        }
        // 1. Tính toán thời lượng (Duration)
        long durationHours = java.time.Duration.between(request.startTime(), request.endTime()).toHours();

        // 2. HARD LIMIT: Không cho phép tạo lịch dài quá 72 giờ
        if (durationHours > 72) {
            throw new IllegalArgumentException("Sự kiện không được vượt quá 72 giờ (3 ngày). Vui lòng tách thành các lịch nhỏ hơn.");
        }
        // 3. Phân loại Schedule Type tự động (Nếu Frontend không gửi lên)
        ScheduleType eventType = request.type();
        if (eventType == null) {
            if (durationHours >= 8 && durationHours < 24) {
                eventType = ScheduleType.LONG_EVENT;
            } else if (durationHours == 24) {
                eventType = ScheduleType.ALL_DAY;
            } else if (durationHours > 24) {
                eventType = ScheduleType.MULTI_DAY;
            } else {
                // Có thể thêm logic: Nếu startTime là 00:00 và endTime là 23:59 -> ALL_DAY
                eventType = ScheduleType.TIME_BLOCK;
            }
        }
        //2. Kiem tra trung lich
        boolean isConflict = scheduleRepository.hasConflict(userId, request.startTime(), request.endTime());
        if (isConflict) {
            log.warn("User {} cố gắng xếp lịch bị trùng từ {} đến {}", userId, request.startTime(), request.endTime());
            throw new IllegalArgumentException("Lịch trình bị trùng với một lịch trình đã tồn tại. Vui lòng chọn thời gian khác.");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy User để tạo lịch"));


        //3. nếu user muốn gắn lịch này cho công việc cụ thể
        Task task = null;
        if (request.taskId() != null) {
            task = taskRepository.findById(request.taskId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy Task để gắn lịch"));
            //  đảm bảo task này thuộc vào user đang tạo lịch
            if (!task.getUser().getId().equals(userId)) {
                throw new IllegalArgumentException("Task không thuộc về User");
            }
        }

        //4. luu sự kiện vào database
        Schedule schedule = Schedule.builder()
                .user(user)
                .task(task)
                .title(request.title())
                .status(ScheduleStatus.PLANNED) // mac dinh tao lich moi se la planned
                .type(eventType)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .build();
        Schedule savedSchedule = scheduleRepository.save(schedule);
        log.info("User {} đã tạo lịch mới: {} title='{}' từ {} đến {}", userId, savedSchedule.getId(), savedSchedule.getTitle(), request.startTime(), request.endTime());
        log.debug("[SCHEDULE] Publishing ScheduleCreatedEvent for scheduleId={}, userId={}", savedSchedule.getId(), userId);
        publisher.publishEvent(new ScheduleCreatedEvent(
                // publish event sau khi save
                this,
                savedSchedule.getId(),
                userId,
                savedSchedule.getTitle(),
                savedSchedule.getStartTime(),
                savedSchedule.getEndTime()
        ));
        log.info("[SCHEDULE] ScheduleCreatedEvent published for scheduleId={}, userId={}", savedSchedule.getId(), userId);
        return scheduleMapper.toScheduleResponse(savedSchedule);
    }

    // get schedule cua user
    @Override
    @Transactional
    public List<ScheduleResponse> getSchedules(UUID userId, OffsetDateTime start, OffsetDateTime end) {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Thời gian bắt đầu phải trước thời gian kết thúc");
        }
        // lấy thông tin cấu hình (Preferences) của user để áp dụng logic lọc lịch theo thời gian làm việc nếu cần thiết
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy User để lấy lịch"));
        // Neu user chua co time zone , mac dinh cua he thong
        String userTimeZoneStr = (user.getTimezone() != null) ? user.getTimezone() : "UTC";
        java.time.ZoneId userTimeZone = java.time.ZoneId.of(userTimeZoneStr);

        List<Schedule> schedules = scheduleRepository.findByUserIdAndStartTimeBetweenOrderByStartTimeAsc(userId, start, end);
        return schedules.stream()
                .map(schedule -> scheduleMapper.toScheduleResponse(schedule, userTimeZone))
                .collect(Collectors.toList());
    }

    // get schedule detail
    @Override
    public ScheduleResponse getScheduleById(UUID userId, Long scheduleId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy User để lấy lịch"));
        Schedule schedule = scheduleRepository.findByIdAndUserId(scheduleId, userId);
        return scheduleMapper.toScheduleResponse(schedule);
    }

    // update schedule
    @Override
    @Transactional
    public ScheduleResponse updateSchedule(UUID userId, Long scheduleId, ScheduleUpdateRequest request) {
        if (request.startTime().isAfter(request.endTime())) {
            throw new IllegalArgumentException("Thời gian bắt đầu phải trước thời gian kết thúc");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy User để cập nhật lịch"));
        Schedule schedule = scheduleRepository.findByIdAndUserId(scheduleId, userId);
        if (schedule == null) {
            throw new IllegalArgumentException("Không tìm thấy Schedule để cập nhật");
        }
        // Kiem tra trung lich khi update (ngoai tru lich hien tai)
        // Gọi hàm check conflict có LOẠI TRỪ ID hiện tại
        // 3. TỐI ƯU: Chỉ check conflict nếu User thực sự thay đổi thời gian
        boolean isTimeChanged = schedule.getStartTime().isEqual(request.startTime())
                || schedule.getEndTime().isEqual(request.endTime());
        log.info(("kieu hien tai {} "), isTimeChanged);
        if (isTimeChanged) {
            boolean isConflict = scheduleRepository.hasConflictForUpdate(
                    userId,
                    scheduleId,
                    request.startTime(),
                    request.endTime()
            );
            if (isConflict) {
                log.warn("User {} cố gắng cập nhật lịch bị trùng từ {} đến {}", userId, request.startTime(), request.endTime());
                throw new IllegalArgumentException("Lịch trình bị trùng với một lịch trình đã tồn tại. Vui lòng chọn thời gian khác.");
            }
        }

        // Neu user muon gan lich cho task thi kiem tra task do co thuoc ve user hay khong
        Task task = null;
        if (request.taskId() != null) {
            task = taskRepository.findById(request.taskId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy Task để gắn lịch"));
            if (!task.getUser().getId().equals(userId)) {
                throw new IllegalArgumentException("Task không thuộc về User");
            }

            // Nếu task đang có trạng thái COMPLETED mà user muốn gắn lịch thì sẽ không cho phép
            if (task.getStatus() == TaskStatus.DONE) {
                throw new IllegalArgumentException("Không thể gắn lịch cho Task đã hoàn thành");
            }
        }

        // Cập nhật thông tin lịch

        if (request.title() != null) {
            schedule.setTitle(request.title());
        }
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setTask(task); // có thể gán null nếu request.taskId() là null
        schedule.setStatus(request.status());
        Schedule updatedSchedule = scheduleRepository.save(schedule);
        log.info("User {} đã cập nhật lịch: {} từ {} đến {}", userId, updatedSchedule.getId(), request.startTime(), request.endTime());

        // tan dung usermapper de lay time zone cua user de ep lich ve dung time zone khi tra ve cho client
        String userTimeZoneStr = (user.getTimezone() != null) ? user.getTimezone() : "UTC";
        java.time.ZoneId userTimeZone = java.time.ZoneId.of(userTimeZoneStr);
        return scheduleMapper.toScheduleResponse(updatedSchedule, userTimeZone);
    }

    // delete schedule
    @Override
    @Transactional
    public void deleteSchedule(UUID userId, Long scheduleId) {
        Schedule schedule = scheduleRepository.findByIdAndUserId(scheduleId, userId);
        if (schedule == null) {
            throw new IllegalArgumentException("Không tìm thấy Schedule hoăc Schedule không thuộc về bạn");
        }
        schedule.setDeletedAt(OffsetDateTime.now());
        scheduleRepository.save(schedule);
        log.info("User {} đã xóa lịch: {} ", userId, scheduleId);
    }


    // Thuật toán gộp trùng lịch
    // Hàm helper gộp các khoảng lịch bị trồng chéo nhau
    private List<TimeSlot> mergeBusyIntervals(List<TimeSlot> busySlots) {
        if (busySlots == null || busySlots.isEmpty()) {
            return new ArrayList<>();
        }
        // sắp xếp các lịch bận theo tg bắt đầu
        busySlots.sort(Comparator.comparing(TimeSlot::startTime));
        // tạo 1 mảng mới để lưu các lịch đã được gộp
        List<TimeSlot> mergedSlots = new ArrayList<>();
        // tạo currentSlot đầu tiên là lịch bận đầu tiên sau khi đã sắp xếp
        TimeSlot currentSlot = busySlots.get(0);
        for (int i = 0; i < busySlots.size(); i++) {
            // tạo nextSlot là lịch bận tiếp theo dùng để kiểm tra có trùng lịch hay không
            TimeSlot nextSlot = busySlots.get(i);
            // nếu lịch bận tiếp theo có thời gian bắt đầu trước thời gian kết thúc của lịch bận hiện tại thì có nghĩa là 2 lịch này bị trùng nhau
            if (currentSlot.endTime().isAfter(nextSlot.startTime())) {
                // nếu trùng thì gộp lại, end time là mốc xa nhất
                OffsetDateTime maxEnd = currentSlot.endTime().isAfter(nextSlot.endTime()) ? currentSlot.endTime() : nextSlot.endTime();
                currentSlot = new TimeSlot(currentSlot.startTime(), maxEnd);
            } else {
                // không trùng thì đẩy vào mảng mergedSlots và cập nhật currentSlot thành lịch bận tiếp theo
                mergedSlots.add(currentSlot);
                currentSlot = nextSlot;
            }
        }
        // đẩy slot cuối cùng vào mảng mergedSlots
        mergedSlots.add(currentSlot);
        return mergedSlots;
    }


    // tìm time free slot cho user vào 1 ngày cụ thể dựa trên lịch đã có của user trong ngày đó
    // , thuật toán sẽ lấy tất cả lịch bận của user trong ngày đó, gộp các lịch bận bị trùng nhau lại
    // thành các khoảng thời gian bận duy nhất, sau đó tìm ra các khoảng thời gian trống giữa các khoảng thời gian bận đã được gộp để trả về cho client
    @Override
    public List<TimeSlot> findFreeSlots(UUID userId, LocalDate date, Long durationMinutes) {
        // cấu hình biên giới ngày làm việc
        // lấy user ra để lấy time zone của họ
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy User để tìm lịch trống"));
        ZoneId zoneId = ZoneId.of(user.getTimezone());
        OffsetDateTime dayStart = date.atTime(user.getWorkingHourStart()).atZone(zoneId).toOffsetDateTime();
        // Logic xử lý giờ kết thúc an toàn
        LocalTime endStyle = user.getWorkingHourEnd();
        OffsetDateTime dayEnd;

        // Nếu giờ kết thúc là nửa đêm (00:00) hoặc nhỏ hơn giờ bắt đầu (lịch làm việc qua đêm)
        if (endStyle.equals(LocalTime.MIDNIGHT) || endStyle.isBefore(user.getWorkingHourStart())) {
            // Tịnh tiến mốc kết thúc sang ngày hôm sau
            dayEnd = date.plusDays(1).atTime(endStyle).atZone(zoneId).toOffsetDateTime();
        } else {
            dayEnd = date.atTime(endStyle).atZone(zoneId).toOffsetDateTime();
        }

        // lấy toàn bộ lịch bận trong ngày của user
        List<Schedule> dailySchedules = scheduleRepository.findOverlappingSchedules(userId, dayStart, dayEnd);
        // ép kiểu schedule về timeslot và chặn vượt quá biên giới ngày làm việc
        List<TimeSlot> busySlots = new ArrayList<>();
        for (Schedule schedule : dailySchedules) {
            // đảm bảo lịch bận không bị tràn ra ngoài
            // Ép lịch bận từ DB (đang là Z) về đúng múi giờ của User
            OffsetDateTime normalizedStart = schedule.getStartTime().atZoneSameInstant(zoneId).toOffsetDateTime();
            OffsetDateTime normalizedEnd = schedule.getEndTime().atZoneSameInstant(zoneId).toOffsetDateTime();
            // startTime phải lớn hơn hoặc bằng dayStart, nếu nhỏ hơn thì gán lại bằng dayStart
            OffsetDateTime startTime = normalizedStart.isBefore(dayStart) ? dayStart : normalizedStart;
            // endTime phaỉ nhỏ hơn hoặc bằng dayEnd, nếu lớn hơn thì gán lại bằng dayEnd
            OffsetDateTime endTime = normalizedEnd.isAfter(dayEnd) ? dayEnd : normalizedEnd;
            // bo qua các sự kiện nhỏ
            if (startTime.isBefore(endTime)) {
                busySlots.add(new TimeSlot(startTime, endTime));
            }
        }
        // goi thuật toán gộp lịch
        List<TimeSlot> mergedSlots = mergeBusyIntervals(busySlots);
        // quét tìm các khoảng tg rãnh
        List<TimeSlot> freeSlots = new ArrayList<>();
        OffsetDateTime currentStart = dayStart;

        System.out.println("--- DEBUG FREE SLOTS ---");
        System.out.println("Cửa sổ tìm kiếm: " + dayStart + " TỚI " + dayEnd);
        System.out.println("Số lượng lịch bận quét được: " + dailySchedules.size());
        for (TimeSlot busy : mergedSlots) {
            // compare khoảng cách từ hiện tại đến lúc bắt đầu bận, xem có đủ time không
            // -> chuyen ve phut
            long freeMinutes = Duration.between(currentStart, busy.startTime()).toMinutes();
            if (freeMinutes >= durationMinutes)
                freeSlots.add(new TimeSlot(currentStart, busy.startTime()));
            // cập nhật lại mốc xuất phát hiện tại thành lúc kết thúc bận hiện tại để tiếp tục quét
            if (currentStart.isBefore(busy.endTime()))
                currentStart = busy.endTime();
            System.out.println("Khối bận thực tế (đã ép zone): " + busy.startTime() + " -> " + busy.endTime());
        }
        // kiểm tra từ lúc kết thúc sự kiện cuối cùng đến lúc kết thúc ngày làm việc xem có đủ time không
        long lastGap = Duration.between(currentStart, dayEnd).toMinutes();
        if (lastGap >= durationMinutes) {
            freeSlots.add(new TimeSlot(currentStart, dayEnd));
        }
        return freeSlots;
    }
}
