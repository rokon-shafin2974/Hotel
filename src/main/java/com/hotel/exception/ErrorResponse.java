package com.hotel.exception;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(LocalDateTime timestamp, int status, String errorCode, String message,
                            String path, String errorId, List<String> details) {}
