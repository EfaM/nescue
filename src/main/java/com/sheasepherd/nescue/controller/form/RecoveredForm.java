package com.sheasepherd.nescue.controller.form;

import com.sheasepherd.nescue.model.Person;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;


public class RecoveredForm {

    @NotBlank @Pattern(regexp = "|" + Person.PHONE_REG)
    private String phoneNumber;

    public RecoveredForm() {}

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
