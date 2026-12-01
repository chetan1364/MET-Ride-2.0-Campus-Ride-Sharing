package com.metbkc.metride.util;

/**
 * A sealed-class-style generic wrapper for network/repository results.
 *
 * Usage in ViewModels:
 * <pre>
 *   MutableLiveData<Result<DashboardDto.DashboardData>> state = new MutableLiveData<>();
 *   state.setValue(Result.loading());
 *   // on success:
 *   state.setValue(Result.success(data));
 *   // on error:
 *   state.setValue(Result.error("Something went wrong"));
 * </pre>
 */
public class Result<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    public final Status status;
    public final T data;
    public final String message;

    private Result(Status status, T data, String message) {
        this.status  = status;
        this.data    = data;
        this.message = message;
    }

    public static <T> Result<T> loading() {
        return new Result<>(Status.LOADING, null, null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(Status.SUCCESS, data, null);
    }

    public static <T> Result<T> error(String message) {
        return new Result<>(Status.ERROR, null, message);
    }

    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isError()   { return status == Status.ERROR; }

    public T getData()         { return data; }
    public String getMessage() { return message; }

    @Override
    public String toString() {
        return "Result{status=" + status + ", message='" + message + "'}";
    }
}
