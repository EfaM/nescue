package com.sheasepherd.nescue.controller.form;

import com.sheasepherd.nescue.model.Person;
import com.sheasepherd.nescue.model.NetSize;
import jakarta.validation.constraints.*;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

public class ReportForm {
    @NotNull
    @DecimalMin(value="-90", message = "{latitude.degreeRange}")
    @DecimalMax(value="90", message = "{latitude.degreeRange}")
    private BigDecimal latitude;

    @NotNull
    @DecimalMin(value="-180", message = "{longitude.degreeRange}")
    @DecimalMax(value="180", message = "{longitude.degreeRange}")
    private BigDecimal longitude;

    @NotNull
    private NetSize netSize;

    private String firstname;

    private String lastname;

    @Pattern(regexp = "|" + Person.PHONE_REG)
    private String phoneNumber;

    @AssertTrue
    public boolean isCompleteContactDataInForm(){
        if (StringUtils.hasText(firstname) && StringUtils.hasText(lastname) && StringUtils.hasText(phoneNumber)){ //Alle Kontaktdaten
            return true;
        } else if (!StringUtils.hasText(firstname) && !StringUtils.hasText(lastname) && !StringUtils.hasText(phoneNumber)) { //Keine Kontaktdaten enthalten
            return true;
        }
        return false;
    }

    public ReportForm(){}

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }


    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public NetSize getNetSize() {
        return netSize;
    }

    public void setNetSize(NetSize netSize) {
        this.netSize = netSize;
    }


    public String getFirstname() {
        return firstname;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }


    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }


    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
