package com.sheasepherd.nescue.controller;

import com.sheasepherd.nescue.model.Net;
import com.sheasepherd.nescue.model.Size;
import com.sheasepherd.nescue.model.Status;

import java.math.BigDecimal;
import java.util.UUID;

public record NetPointer(UUID id, BigDecimal latitude, BigDecimal longitude, Size size, Status status){
    static NetPointer from (Net net){
        return new NetPointer(
                net.getId(),
                net.getCoordinates().getLatitude(),
                net.getCoordinates().getLongitude(),
                net.getSize(),
                net.getStatus()
        );
    }
}
