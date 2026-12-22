package com.sheasepherd.nescue.controller;

import com.sheasepherd.nescue.model.Net;
import com.sheasepherd.nescue.model.NetStatus;
import com.sheasepherd.nescue.model.NetSize;

import java.math.BigDecimal;
import java.util.UUID;

public record NetPointer(UUID id, BigDecimal latitude, BigDecimal longitude, NetSize netSize, NetStatus netStatus){
    static NetPointer from (Net net){
        return new NetPointer(
                net.getId(),
                net.getCoordinates().getLatitude(),
                net.getCoordinates().getLongitude(),
                net.getNetSize(),
                net.getNetStatus()
        );
    }
}
