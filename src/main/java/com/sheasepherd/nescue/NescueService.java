package com.sheasepherd.nescue;

import com.sheasepherd.nescue.dao.NetDAO;
import com.sheasepherd.nescue.dao.NetEventDAO;
import com.sheasepherd.nescue.dao.PersonDAO;

import com.sheasepherd.nescue.exception.NetNotFoundException;
import com.sheasepherd.nescue.exception.WrongPhoneNumberException;
import com.sheasepherd.nescue.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    public void reportNet(String firstname, String lastname, String phoneNumber, NetSize netSize, Coordinates coordinates){

        Net currentNet = netDAO.save(new Net(coordinates, netSize));
        Person currentPerson = null;

        if (phoneNumber != null && !phoneNumber.isBlank()) {
            currentPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);
        }

        netEventDAO.save(new NetEvent(currentNet, currentPerson, EventStatus.REPORT, coordinates)); // Beim anonymen Melden netFinder bleibt null, da nichts eingetragen oder gefunden wurde
    }

    @Transactional
    public void assignNet(String firstname, String lastname, String phoneNumber, UUID netId){

        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if(currentNet.getNetStatus() != NetStatus.REPORTED){
            throw new IllegalStateException("Nur gemeldete und nicht zugeordnete Netze können zugewiesen werden.");
        }

        Person currentPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);

        currentNet.setNetStatus(NetStatus.RECOVERY); // Netzstatus: In Bergung
        currentNet.setAssignedPerson(currentPerson); // Netz: Neue zugeordnete Person

        netEventDAO.save(new NetEvent(currentNet, currentPerson, EventStatus.ASSIGN, null)); // Neues Netz-Event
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
        return netDAO.findByNetStatusNotOrderByCoordinatesLatitudeAsc(NetStatus.RECOVERED); // Damit können geborgene Netze bereits ausgeklammert werden
    }

    @Transactional
    public void recoverNet(UUID netId, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));
        Person assignedPerson = currentNet.getAssignedPerson();

        if (currentNet.getNetStatus() != NetStatus.RECOVERY){
            throw new IllegalStateException("Das Netz kann nur geborgen werden, wenn es vorher bereits in Bergung war.");
        }

        if (!isPersonAssignedToTheNet(currentNet, phoneNumber)){
            throw new WrongPhoneNumberException(currentNet.getCoordinates().getLatitude(), currentNet.getCoordinates().getLongitude());
        }

        currentNet.setNetStatus(NetStatus.RECOVERED);
        netEventDAO.save(new NetEvent(currentNet, assignedPerson, EventStatus.RECOVER, null));
    }

    @Transactional
    public void unassignNet(UUID netId, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if (currentNet.getNetStatus() != NetStatus.RECOVERY){
            throw new IllegalStateException("Aus dem Netz kann sich nur ausgetragen werden, wenn es vorher bereits in Bergung war.");
        }

        Person assignedPerson = currentNet.getAssignedPerson();

        if (!isPersonAssignedToTheNet(currentNet, phoneNumber)){
            throw new WrongPhoneNumberException(currentNet.getCoordinates().getLatitude(), currentNet.getCoordinates().getLongitude());
        }

        currentNet.setNetStatus(NetStatus.REPORTED);
        currentNet.setAssignedPerson(null);
        netEventDAO.save(new NetEvent(currentNet, assignedPerson, EventStatus.UNASSIGN, null));
    }

    private boolean isPersonAssignedToTheNet(Net net, String phoneNumber){
        Person assignedPerson = net.getAssignedPerson();

        return assignedPerson.getPhoneNumber().equals(phoneNumber);
    }

    @Transactional
    public void reportMissingNet(UUID netId, String firstname, String lastname, String phoneNumber) {
        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if (currentNet.getNetStatus() != NetStatus.RECOVERY && currentNet.getNetStatus() != NetStatus.REPORTED){
            throw new IllegalStateException("Das Netz kann nur als verschollen gemeldet werden werden, wenn es vorher bereits entweder gemeldet war oder sich in Bergung befand.");
        }

        Person reportingAsMissingPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);

        currentNet.setNetStatus(NetStatus.MISSING);
        currentNet.setAssignedPerson(null);
        netEventDAO.save(new NetEvent(currentNet, reportingAsMissingPerson, EventStatus.MISSING, null));
    }

    @Transactional
    public void resightNet(UUID netId, String firstname, String lastname, String phoneNumber, Coordinates coordinates) {

        Net currentNet = netDAO.findById(netId).orElseThrow(() -> new NetNotFoundException(netId));

        if(currentNet.getNetStatus() != NetStatus.MISSING){
            throw new IllegalStateException("Nur verschollene Netze können als wieder gesichtet gemeldet werden.");
        }

        Person currentPerson = null;

        if (phoneNumber != null && !phoneNumber.isBlank()) {
            currentPerson = createOrFindAndUpdatePersonHelper(firstname, lastname, phoneNumber);
        }

        currentNet.setCoordinates(coordinates);
        currentNet.setNetStatus(NetStatus.REPORTED);
        netEventDAO.save(new NetEvent(currentNet, currentPerson, EventStatus.RESIGHT, coordinates));

    }
}
