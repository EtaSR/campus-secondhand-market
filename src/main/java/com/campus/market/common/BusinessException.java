package com.campus.market.common;

/**
 * 业务异常，携带用户可读的提示信息
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
