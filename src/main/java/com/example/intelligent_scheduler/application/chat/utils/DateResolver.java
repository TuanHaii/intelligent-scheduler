package com.example.intelligent_scheduler.application.chat.utils;


import com.joestelmach.natty.DateGroup;
import com.joestelmach.natty.Parser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.InvalidDataAccessResourceUsageException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class DateResolver {
    private static final Logger log = LoggerFactory.getLogger(DateResolver.class);
    private static final Pattern DD_MM_PATTERN = Pattern.compile("^(\\d{1,2})/(\\d{1,2})$");
    private static final Pattern DD_MM_YYYY_PATTERN = Pattern.compile("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$");

    private static final Pattern VI_HOM_NAY = Pattern.compile("\\bhôm\\s*nay\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern VI_NGAY_MAI = Pattern.compile("\\bngày\\s*mai\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern VI_HOM_QUA = Pattern.compile("\\bhôm\\s*qua\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern VI_NGAY_KIA = Pattern.compile("\\bngày\\s*kia\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern VI_HOM_KIA = Pattern.compile("\\bhôm\\s*kia\\b", Pattern.CASE_INSENSITIVE);

    public static LocalDate resolveDate(String input){
        if (input == null || input.isBlank()) {
            throw new InvalidDataAccessResourceUsageException("Date input cannot be empty");
        }
        String trimmed = input.trim();
        // 1) Tìm dd/MM/yyyy ở BẤT KỲ đâu trong câu
        Matcher ddMmYyyyMatcher = DD_MM_YYYY_PATTERN.matcher(trimmed);
        if (ddMmYyyyMatcher.find()) {
            String day = ddMmYyyyMatcher.group(1);
            String month = ddMmYyyyMatcher.group(2);
            String year = ddMmYyyyMatcher.group(3);
            return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
        }

        // 2) Tìm dd/MM ở BẤT KỲ đâu trong câu
        Matcher ddMmMatcher = DD_MM_PATTERN.matcher(trimmed);
        if (ddMmMatcher.find()) {
            String day = ddMmMatcher.group(1);
            String month = ddMmMatcher.group(2);
            int currentYear = LocalDate.now().getYear();
            return LocalDate.of(currentYear, Integer.parseInt(month), Integer.parseInt(day));
        }

        // 3) Tiền xử lý từ khóa tiếng Việt trước khi dùng Natty
        String preprocessed = preprocessVietnamese(trimmed);
        if (!preprocessed.equals(trimmed)) {
            log.info("Preprocessed Vietnamese date input: original={}, preprocessed={}", trimmed, preprocessed);
        }

        // 4) Fallback dùng Natty
        return parseNaturalLanguage(preprocessed);
    }

    private static String preprocessVietnamese(String input) {
        String result = input;
        result = VI_HOM_NAY.matcher(result).replaceAll("today");
        result = VI_NGAY_MAI.matcher(result).replaceAll("tomorrow");
        result = VI_HOM_QUA.matcher(result).replaceAll("yesterday");
        result = VI_NGAY_KIA.matcher(result).replaceAll("day after tomorrow");
        result = VI_HOM_KIA.matcher(result).replaceAll("day before yesterday");

        result = result.replaceAll("(?i)\\bthứ\\s*hai\\b", "monday");
        result = result.replaceAll("(?i)\\bthứ\\s*2\\b", "monday");
        result = result.replaceAll("(?i)\\bthứ\\s*ba\\b", "tuesday");
        result = result.replaceAll("(?i)\\bthứ\\s*3\\b", "tuesday");
        result = result.replaceAll("(?i)\\bthứ\\s*tư\\b", "wednesday");
        result = result.replaceAll("(?i)\\bthứ\\s*4\\b", "wednesday");
        result = result.replaceAll("(?i)\\bthứ\\s*năm\\b", "thursday");
        result = result.replaceAll("(?i)\\bthứ\\s*5\\b", "thursday");
        result = result.replaceAll("(?i)\\bthứ\\s*sáu\\b", "friday");
        result = result.replaceAll("(?i)\\bthứ\\s*6\\b", "friday");
        result = result.replaceAll("(?i)\\bthứ\\s*bảy\\b", "saturday");
        result = result.replaceAll("(?i)\\bthứ\\s*7\\b", "saturday");
        result = result.replaceAll("(?i)\\bchủ\\s*nhật\\b", "sunday");

        return result;
    }
    private static LocalDate parseDdMmFormat(String day, String month){
        try{
            int d = Integer.parseInt(day);
            int m = Integer.parseInt(month);
            int currentYear = LocalDate.now().getYear();
            LocalDate parsed = LocalDate.of(currentYear, m, d);
            log.info("Parsed dd/MM format: input={}/{}, resolved={}", day, month, parsed);
            return parsed;
        } catch (Exception e) {
            log.warn("Failed to parse dd/MM format: {}/{}, error={}", day, month, e.getMessage());
            throw new InvalidDataAccessResourceUsageException("Invalid date format: " + day + "/" + month);
        }
    }
    private static LocalDate parseDdMmYyyyFormat(String day, String month, String year){
        try{
            int d = Integer.parseInt(day);
            int m = Integer.parseInt(month);
            int y = Integer.parseInt(year);
            LocalDate parsed = LocalDate.of(y,m , d);
            log.info("Parsed dd/MM/yyyy format: input={}/{}/{}, resolved={}", day, month, year, parsed);
            return parsed;
        } catch (Exception e) {
            log.warn("Failed to parse dd/MM/yyyy format: {}/{}, error={}", day, month, year, e.getMessage());
            throw new InvalidDataAccessResourceUsageException("Invalid date format: " + day + "/" + month + "/" + year);
        }
    }
    private static LocalDate parseNaturalLanguage(String input){
        try{
            Parser parser = new Parser();
            List<DateGroup> groups = parser.parse(input);
            if(groups.isEmpty()){
                log.warn("Failed to parse natural language: {}", input);
                throw new InvalidDataAccessResourceUsageException("Failed to parse natural language: " + input);
            }
            Date date = groups.getFirst().getDates().getFirst();
            LocalDate result = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            // validation result
            LocalDate today = LocalDate.now();
            LocalDate sixMonthsAgo = today.minusMonths(6);
            LocalDate twoYearsLater = today.plusYears(2);
            if (result.isBefore(sixMonthsAgo) || result.isAfter(twoYearsLater)) {
                log.warn("Parsed date seems out of normal range. input={}, result={}, today={}", input, result, today);
            }

            log.info("Parsed natural language: input={}, resolved={}", input, result);
            return result;
        } catch (Exception e) {
            log.error("Failed to parse natural language date: input={}, error={}", input, e.getMessage());
            throw new InvalidDataAccessResourceUsageException("Failed to parse date: " + input + ". Error: " + e.getMessage());
        }
    }
}
