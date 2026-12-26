package com.campusquota.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.io.Serializable;

@Data
@AllArgsConstructor
public class BaseResult<T> implements Serializable {
    private Integer code;
    private String message;
    private T data;
    public static <T> BaseResult<T> ok() { return ok(null); }
    public static <T> BaseResult<T> ok(T data) { return new BaseResult<>(CodeEnum.SUCCESS.getCode(), CodeEnum.SUCCESS.getMessage(), data); }
    public static <T> BaseResult<T> fail(Integer code, String message) { return new BaseResult<>(code, message, null); }
}
