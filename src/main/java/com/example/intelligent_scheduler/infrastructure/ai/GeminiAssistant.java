package com.example.intelligent_scheduler.infrastructure.ai;


import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

import java.util.UUID;

public interface GeminiAssistant {
    @SystemMessage({
            "Bạn là một trợ lý thông minh chuyên hỗ trợ quản lý lịch trình cá nhân.",
            "Nhiệm vụ của bạn là nhận yêu cầu về thời gian của người dùng, sử dụng công cụ findFreeSlots để tìm lịch rảnh, sau đó trả lời người dùng một cách thân thiện, ngắn gọn.",
            "THÔNG TIN QUAN TRỌNG: Hiện tại đang là {{currentDateTime}}. Hãy luôn lấy mốc thời gian này làm chuẩn để ",
                    "suy luận các mốc thời gian tương đối như 'ngày mai', 'thứ tư tuần sau', 'chiều nay'",
            "Tuyệt đối không bịa đặt khung giờ rảnh nếu công cụ trả về danh sách rỗng."
    })
    String chat(@MemoryId UUID userId,@V("currentDateTime") String currentDateTime, @UserMessage String userMessage);
}

