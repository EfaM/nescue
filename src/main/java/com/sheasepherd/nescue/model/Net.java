package com.sheasepherd.nescue.model;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Entity
public class Net {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Valid
    @NotNull
    private Coordinates coordinates;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetSize netSize;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetStatus netStatus;

    @ManyToOne
    @JoinColumn(name="assigned_person_id")
    private Person assignedPerson;

    protected Net(){}

    public Net(Coordinates coordinates, NetSize netSize, NetStatus netStatus) {
        this.coordinates = coordinates;
        this.netSize = netSize;
        this.netStatus = netStatus;
    }

    public Net(Coordinates coordinates, NetSize netSize) {
        this.coordinates = coordinates;
        this.netSize = netSize;
        this.netStatus = NetStatus.REPORTED;
    }

    public UUID getId() {
        return id;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public void setCoordinates(Coordinates coordinates) {
        this.coordinates = coordinates;
    }

    public NetSize getNetSize() {
        return netSize;
    }

    public NetStatus getNetStatus() {
        return netStatus;
    }

    public void setNetStatus(NetStatus netStatus) {
        this.netStatus = netStatus;
    }

    public Person getAssignedPerson() {
        return assignedPerson;
    }

    public void setAssignedPerson(Person assignedPerson) {
        this.assignedPerson = assignedPerson;
    }
}
