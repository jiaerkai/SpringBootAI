package org.spring.boot.admin.ai.code.utils;

public enum TypeUtils {
	
	/*********************请求状态**********************/
	/**
     * 请求成功
     */
    SUCCESS(200,"请求成功"),
    /**
     * 接口不存在
     */
    NOT_FOUND (404,"接口不存在"),
    /**
     * 请求失败
     */
    FAILED (400,"请求失败"),
    /**
     * 服务器内部出错
     */
    SERVER_ERROR (500,"服务器内部出错");
    
	
	private TypeUtils(int code, String message) {
        this.code = code;
        this.message = message;
    }
	
	// 关键方法：通过整数值获取枚举实例
    public static TypeUtils fromValue(int code) {
        for (TypeUtils status : TypeUtils.values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("无效的状态值: " + code);
    }
    
    /**
     * 状态
     */
    private int code;
    /**
     * 消息
     */
    private String message;
    /**
     * 状态
     */
    public int getCode() {
        return code;
    }
    /**
     * 状态
     */
    public void setCode(int code) {
        this.code = code;
    }
    /**
     * 消息
     */
    public String getMessage() {
        return message;
    }
    /**
     * 消息
     */
    public void setMessage(String message) {
        this.message = message;
    }

}
