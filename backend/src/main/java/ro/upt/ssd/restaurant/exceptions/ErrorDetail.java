package ro.upt.ssd.restaurant.exceptions;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ErrorDetail {
    private LocalDateTime time;

    private String errorMessage;

    public ErrorDetail(String errorMessage) {
        this.time = LocalDateTime.now();
        this.errorMessage = errorMessage;
    }
}
