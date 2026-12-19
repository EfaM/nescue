package com.sheasepherd.nescue.exception;

import com.sheasepherd.nescue.model.Coordinates;

import java.math.BigDecimal;

public class WrongPhoneNumberException extends RuntimeException {

    public WrongPhoneNumberException(BigDecimal longitude, BigDecimal latitude) {
        super("Die Telefonnummer past nicht zum gewählten Geisternetz: LAT " + latitude+ "| LONG" + longitude);
    }
}
