package org.spring.boot.admin.ai.code.utils;

import lombok.Data;

@Data
public class ResponseResult {
	
	/**
     * 状态
     */
    private int code;
    /**
     * 返回是否成功
     */
    private Boolean success;
    /**
     * 消息
     */
    private String message;
    /**
     * 数据对象
     */
    private Object data;
    
    public ResponseResult() {
		super();
		// TODO Auto-generated constructor stub
	}

    public ResponseResult(TypeUtils responseStatusEnum) {
        this.code = responseStatusEnum.getCode();
        this.message = responseStatusEnum.getMessage();
    }

    /**
     * 成功返回
     */
    public static ResponseResult SUCCESS() {
        ResponseResult responseResult = new ResponseResult(TypeUtils.SUCCESS);
        responseResult.setSuccess(true);
        return responseResult;
    }

    /**
     * 成功返回，带消息说明
     */
    public static ResponseResult SUCCESS(String message) {
        ResponseResult responseResult = new ResponseResult(TypeUtils.SUCCESS);
        responseResult.setMessage(message);
        responseResult.setSuccess(true);
        return responseResult;
    }

    /**
     * 失败返回
     */
    public static ResponseResult FAILED() {
        ResponseResult responseResult = new ResponseResult(TypeUtils.FAILED);
        responseResult.setSuccess(false);
        return responseResult;
    }

    /**
     * 失败返回，带消息说明
     */
    public static ResponseResult FAILED(String message) {
        ResponseResult responseResult = new ResponseResult(TypeUtils.FAILED);
        responseResult.setMessage(message);
        responseResult.setSuccess(false);
        return responseResult;
    }
    
    
    /**
     * 服务器内部出错
     */
    public static ResponseResult SERVER_ERROR() {
        ResponseResult responseResult = new ResponseResult(TypeUtils.FAILED);
        responseResult.setSuccess(false);
        return responseResult;
    }

    /**
     * 服务器内部出错
     */
    public static ResponseResult SERVER_ERROR(String message) {
        ResponseResult responseResult = new ResponseResult(TypeUtils.SERVER_ERROR);
        responseResult.setMessage(message);
        responseResult.setSuccess(false);
        return responseResult;
    }
    

    public ResponseResult setData(Object data) {
        this.data = data;
        return this;
    }

	

}
