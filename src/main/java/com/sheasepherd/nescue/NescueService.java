package com.sheasepherd.nescue;

import com.sheasepherd.nescue.dao.NetDAO;
import com.sheasepherd.nescue.dao.NetEventDAO;
import com.sheasepherd.nescue.dao.PersonDAO;

import com.sheasepherd.nescue.exception.NetNotFoundException;
import com.sheasepherd.nescue.exception.WrongPhoneNumberException;
import com.sheasepherd.nescue.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Service
public class NescueService {

    private final NetDAO netDAO;
    private final NetEventDAO netEventDAO;
    private final PersonDAO personDAO;

    public NescueService(NetDAO netDAO, NetEventDAO netEventDAO, PersonDAO personDAO) {
        this.netDAO = netDAO;
        this.netEventDAO = netEventDAO;
        this.personDAO = personDAO;
    }

    @Transactional
    public void reportNet(String firstname, String lastname, String phoneNumber, Size size, Coordinates coordinates){

        Net currentNet = netDAO.save(new Net(coordinates, size));
        Person currentPerson = null;

        if (phoneNumber != null && !phoneNumber.isBlank()) {
            currentPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);
        }

        netEventDAO.save(new NetEvent(currentNet, currentPerson, Event.REPORT, coordinates)); // Beim anonymen Melden netFinder bleibt null, da nichts eingetragen oder gefunden wurde
    }

    @Transactional
    public void assignNet(String firstname, String lastname, String phoneNumber, UUID netId){

        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if(currentNet.getStatus() != Status.REPORTED){
            throw new IllegalStateException("Nur gemeldete und nicht zugeordnete Netze können zugewiesen werden.");
        }

        Person currentPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);

        currentNet.setStatus(Status.RECOVERY); // Netzstatus: In Bergung
        currentNet.setAssignedPerson(currentPerson); // Netz: Neue zugeordnete Person

        netEventDAO.save(new NetEvent(currentNet, currentPerson, Event.ASSIGN, null)); // Neues Netz-Event
    }

    private Person createOrFindAndUpdatePersonHelper(String firstname, String lastname, String phoneNumber) {
        return personDAO.findByPhoneNumber(phoneNumber)
                .map(currentPerson -> {
                    currentPerson.setFirstname(firstname);
                    currentPerson.setLastname(lastname);
                    return currentPerson;
                })
                .orElseGet(()-> personDAO.save(new Person(firstname, lastname, phoneNumber))
        );
    }

    public List<Net> getNetsList(){
        return netDAO.findByStatusNotOrderByCoordinatesLatitudeAsc(Status.RECOVERED); // Damit können geborgene Netze bereits ausgeklammert werden
    }

    @Transactional
    public void recoverNet(UUID netId, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));
        Person assignedPerson = currentNet.getAssignedPerson();

        if (currentNet.getStatus() != Status.RECOVERY){
            throw new IllegalStateException("Das Netz kann nur geborgen werden, wenn es vorher bereits in Bergung war.");
        }

        if (!isPersonAssignedToTheNet(currentNet, phoneNumber)){
            throw new WrongPhoneNumberException(currentNet.getCoordinates().getLatitude(), currentNet.getCoordinates().getLongitude());
        }

        currentNet.setStatus(Status.RECOVERED);
        netEventDAO.save(new NetEvent(currentNet, assignedPerson, Event.RECOVER, null));
    }

    @Transactional
    public void unassignNet(UUID netId, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if (currentNet.getStatus() != Status.RECOVERY){
            throw new IllegalStateException("Aus dem Netz kann sich nur ausgetragen werden, wenn es vorher bereits in Bergung war.");
        }

        Person assignedPerson = currentNet.getAssignedPerson();

        if (!isPersonAssignedToTheNet(currentNet, phoneNumber)){
            throw new WrongPhoneNumberException(currentNet.getCoordinates().getLatitude(), currentNet.getCoordinates().getLongitude());
        }

        currentNet.setStatus(Status.REPORTED);
        currentNet.setAssignedPerson(null);
        netEventDAO.save(new NetEvent(currentNet, assignedPerson, Event.UNASSIGN, null));
    }

    private boolean isPersonAssignedToTheNet(Net net, String phoneNumber){
        Person assignedPerson = net.getAssignedPerson();

        return assignedPerson.getPhoneNumber().equals(phoneNumber);
    }

    @Transactional
    public void reportMissingNet(UUID netId, String firstname, String lastname, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if (currentNet.getStatus() != Status.RECOVERY && currentNet.getStatus() != Status.REPORTED){
            throw new IllegalStateException("Das Netz kann nur als verschollen gemeldet werden werden, wenn es vorher bereits entweder gemeldet war oder sich in Bergung befand.");
        }

        Person reportingAsMissingPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);

        currentNet.setStatus(Status.MISSING);
        currentNet.setAssignedPerson(null);
        netEventDAO.save(new NetEvent(currentNet, reportingAsMissingPerson, Event.MISSING, null));
    }
}
