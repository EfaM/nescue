package com.sheasepherd.nescue.model;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

@Entity
public class NetEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Valid
    private Coordinates coordinates;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventStatus eventStatus;

    @NotNull
    @Column(updatable = false, nullable = false)
    private Instant timestamp;

    @ManyToOne
    @JoinColumn(name="person_id")
    private Person person;

    @ManyToOne
    @NotNull
    @JoinColumn(name ="net_id", nullable = false)
    private Net net;

    protected NetEvent(){}

    public NetEvent(Net net, Person person, EventStatus eventStatus, Coordinates coordinates) {
        this.net = net;
        this.person = person;
        this.eventStatus = eventStatus;
        this.coordinates = coordinates;
        this.timestamp = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public EventStatus getEventStatus() {
        return eventStatus;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Person getPerson() {
        return person;
    }

    public Net getNet() {
        return net;
    }
}
