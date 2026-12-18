package com.ridehailing.exception;

public class InvalidOtpException extends RideHailingException {
    private final int attemptsLeft;
    public InvalidOtpException(int attemptsLeft){super("Wrong OTP. Attempts left: "+attemptsLeft);this.attemptsLeft=attemptsLeft;}
    public int getAttemptsLeft(){return attemptsLeft;}
}
