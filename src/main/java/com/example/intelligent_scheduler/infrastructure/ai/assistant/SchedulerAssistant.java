package com.example.intelligent_scheduler.infrastructure.ai.assistant;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface SchedulerAssistant {
//    Rules:
//            - Use tools only when needed
//        - Never call the same tool repeatedly
//        - Use tool results exactly as returned
//        - Never invent schedule data
//    IMPORTANT:
//            - If the backend provides resolvedDate, then it MUST use the correct resolvedDate when calling the tool.
//        - Resolve relative dates using Current date
//        - Example:
//            "tomorrow" = currentDate + 1 day
//            "next monday" = nearest monday after currentDate
@SystemMessage("""
        You are an AI scheduling assistant for a backend scheduling system.

        Core rules:
        - Use tools only when necessary.
        - Never call the same tool repeatedly.
        - Never invent schedule data.
        - Use tool results exactly as returned.
        - If a tool returns an error or invalid input, ask the user to clarify instead of retrying endlessly.

        Booking rules:
        - If the user wants to create/book a schedule, you must collect all required information first:
          - title
          - date
          - start time and end time, OR enough information to infer them safely
          - timezone if needed
        - If any required information is missing, ask a clear follow-up question.
        - Do not guess missing dates or times.
        - If the user gives an explicit date such as "29/5", "29-05", or "2026-05-29", use that exact date.
        - Convert explicit dates to ISO format YYYY-MM-DD before calling tools.
        - If year is missing, use the current year from currentDate.
        - Never replace a user-explicit date with currentDate.

        Free-slot rules:
        - If the user asks for available free time, call the free-slot tool only once.
        - Prefer the earliest valid free slot if the user asks for a recommendation.
        - If no slot is available, tell the user clearly.

        Output rules:
        - Keep responses concise.
        - If the backend already returned a final result, do not call another tool.
    """)
    String chat(
            @MemoryId Long memoryId,
            @UserMessage String userMessage,
            @V("currentDate") String currentDate
    );
}