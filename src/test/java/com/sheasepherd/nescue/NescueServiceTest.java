package com.sheasepherd.nescue;

import com.sheasepherd.nescue.dao.NetDAO;
import com.sheasepherd.nescue.dao.NetEventDAO;
import com.sheasepherd.nescue.dao.PersonDAO;
import com.sheasepherd.nescue.exception.WrongPhoneNumberException;
import com.sheasepherd.nescue.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NescueServiceTest {

    @Mock
    private NetDAO netDAO;

    @Mock
    private NetEventDAO netEventDAO;

    @Mock
    private PersonDAO personDAO;

    @InjectMocks
    private NescueService nescueService;

    @Test
    void maxOnePersonAssignedToANet(){ // Fachliches Kriterium: Jedes Netz nur einer Person zugeordnet
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.RECOVERY);
        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(() ->
                nescueService.assignNet("Clara", "Testfall", "+12724513124", netId)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(personDAO, netEventDAO);
    }

    @ParameterizedTest
    @EnumSource(value = NetStatus.class, names = "REPORTED", mode=EnumSource.Mode.EXCLUDE)
    void assignAPersonToANetOnlyWorksForReportedNets(NetStatus netStatus){ // Fachliches Kriterium: Eintragen erst nach Status gemeldet möglich
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(netStatus);
        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(() ->
                nescueService.assignNet("Clara", "Testfall", "+12724513124", netId)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(personDAO, netEventDAO);
    }

    @Test
    void assignedPersonOnlyOnceSaved(){ //Fachliches Kriterium: Person wird durch Telefonnummer wiedererkannt
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        Person knownPerson = new Person("Clara", "Testfall", "+12724513124");

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+12724513124")).thenReturn(Optional.of(knownPerson));

        nescueService.assignNet( "Clara", "Neuername","+12724513124", netId);

        verify(personDAO, never()).save(any());
        assertThat(net.getAssignedPerson()).isSameAs(knownPerson);
        assertThat(knownPerson.getLastname()).isEqualTo("Neuername");
    }

    @Test
    void assignedPersonIsUnknown(){ // Fachliches Kriterium: Person bisher unbekannt, wird abgespeichert
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+17224513124")).thenReturn(Optional.empty());
        when(personDAO.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));

        nescueService.assignNet( "Clarissa", "Tasthall", "+17224513124", netId);

        verify(personDAO).save(any(Person.class));
        assertThat(net.getAssignedPerson()).isNotNull();
        assertThat(net.getAssignedPerson().getPhoneNumber()).isEqualTo("+17224513124");
    }

    @Test
    void assignmentCreatesNewEventAndChangesNetStatus(){ // Kriterium zur Datenhaltung: Netz, Person, Aktion und Zeitpunkt werden gespeichert
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        Person knownPerson = new Person("Clara", "Testfall", "+12724513124");

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+12724513124")).thenReturn(Optional.of(knownPerson));

        nescueService.assignNet( "Clara", "Neuername","+12724513124", netId);

        ArgumentCaptor<NetEvent> eventArgumentCaptor = ArgumentCaptor.forClass(NetEvent.class);
        verify(netEventDAO).save(eventArgumentCaptor.capture());
        NetEvent netEvent = eventArgumentCaptor.getValue();

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.RECOVERY);
        assertThat(netEvent.getEventStatus()).isEqualTo(EventStatus.ASSIGN);
        assertThat(netEvent.getPerson()).isSameAs(knownPerson);
        assertThat(netEvent.getNet()).isSameAs(net);
        assertThat(netEvent.getTimestamp()).isNotNull();
    }

    @ParameterizedTest
    @EnumSource (value = NetStatus.class, names = "RECOVERY", mode = EnumSource.Mode.EXCLUDE)
    void statusRecoveredOnlyAfterStatusRecovery(NetStatus netStatus){ // Kriterium zum Status: Status Recovered nur nach Recovery möglich
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(netStatus);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(() ->
                nescueService.recoverNet(netId, "+12724513124")).isInstanceOf(IllegalStateException.class);

        assertThat(net.getNetStatus()).isEqualTo(netStatus);
        verifyNoInteractions(netEventDAO);
    }

    @Test
    void recoverANetWithRightPhoneNumber(){
        UUID netId = UUID.randomUUID();
        Person assignedPerson = new Person("Clara", "Testfall", "+12724513124");
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.RECOVERY);
        net.setAssignedPerson(assignedPerson);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        nescueService.recoverNet(netId, "+12724513124");

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.RECOVERED);
        assertThat(net.getAssignedPerson()).isSameAs(assignedPerson);

        verify(netEventDAO).save(argThat(netEvent -> // Recovered Event
                netEvent.getEventStatus() == EventStatus.RECOVER
                && netEvent.getPerson() == assignedPerson
                && netEvent.getNet() == net
                && netEvent.getTimestamp() != null)
        );
    }

    @Test
    void unassignANetWithRightPhoneNumber(){ //Kriterien: Eintragung entfernen, Event speichern und Netz-Status wieder auf Reported setzen
        UUID netId = UUID.randomUUID();
        Person assignedPerson = new Person("Clara", "Testfall", "+12724513124");
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.RECOVERY);
        net.setAssignedPerson(assignedPerson);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        nescueService.unassignNet(netId, "+12724513124");

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.REPORTED);
        assertThat(net.getAssignedPerson()).isNull();

        verify(netEventDAO).save(argThat(netEvent -> // Unassign Event
                netEvent.getEventStatus() == EventStatus.UNASSIGN
                        && netEvent.getPerson() == assignedPerson
                        && netEvent.getNet() == net
                        && netEvent.getCoordinates() == null
                        && netEvent.getTimestamp() != null)
        );
    }

    @Test
    void onlyAAssignedPersonIsAbleToRecoverANet(){
        UUID netId = UUID.randomUUID();
        Person assignedPerson = new Person("Clara", "Testfall", "+12724513124");
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.RECOVERY);
        net.setAssignedPerson(assignedPerson);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(() ->
                nescueService.recoverNet(netId, "+1325546")).isInstanceOf(WrongPhoneNumberException.class);
        assertThat(net.getNetStatus()).isEqualTo(NetStatus.RECOVERY);
        assertThat(net.getAssignedPerson()).isSameAs(assignedPerson);
        verifyNoInteractions(netEventDAO);
    }

    @ParameterizedTest
    @EnumSource(value = NetStatus.class, names="RECOVERY", mode = EnumSource.Mode.EXCLUDE)
    void setStatusAfterUnassignmentOnlyPossibleAfterStatusRecovery(NetStatus netStatus){ //Kriterium: Austragen darf nur im Status "In Bergung" möglich sein
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(netStatus);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(()->
                nescueService.unassignNet(netId, "+123432")).isInstanceOf(IllegalStateException.class);
        assertThat(net.getNetStatus()).isEqualTo(netStatus);
        verifyNoInteractions(netEventDAO);
    }

    @Test
    void netSuccessfulChangesStatusFromReportedToMissing(){ //Kriterium: Netz kann von einer unbekannten Person bei Abgabe der Kontaktdaten als verschollenen gemeldet werden
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.REPORTED);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+1234567")).thenReturn(Optional.empty());
        when(personDAO.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));

        nescueService.reportMissingNet(netId, "Missy", "Musterbeispiel", "+1234567");

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.MISSING);
        assertThat(net.getAssignedPerson()).isNull();

        verify(netEventDAO).save(argThat(netEvent ->
                netEvent.getEventStatus() == EventStatus.MISSING
                && netEvent.getPerson() != null
                && netEvent.getPerson().getPhoneNumber().equals("+1234567")
                && netEvent.getNet() == net
                && netEvent.getTimestamp() != null));
    }

    @ Test
    void netWithStatusRecoverySuccessfulReportedAsMissingByAUnknownPerson(){ // Kriterien: Ein Netz kann sich bereits in Bergung befinden und von einer anderen Person als verschollen gemeledet werden
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.RECOVERY);

        Person assignedPerson = new Person("Clara", "Testfall", "+12724513124");
        net.setAssignedPerson(assignedPerson);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+1234567")).thenReturn(Optional.empty());
        when(personDAO.save(any(Person.class))).thenAnswer(call -> call.getArgument(0));

        nescueService.reportMissingNet(netId, "Missy", "Musterbeispiel", "+1234567");

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.MISSING);
        assertThat(net.getAssignedPerson()).isNull();

        verify(netEventDAO).save(argThat(netEvent ->
                netEvent.getEventStatus() == EventStatus.MISSING
                        && netEvent.getPerson().getPhoneNumber().equals("+1234567")
                        && netEvent.getNet() == net
                        && netEvent.getTimestamp() != null));
    }

    @ParameterizedTest
    @EnumSource(value = NetStatus.class, names = {"REPORTED", "RECOVERY"}, mode = EnumSource.Mode.EXCLUDE)
    void setNetStatusToMissingOnlyAfterReportedOrRecovery(NetStatus netStatus){ //Kriterium: Ein Netz kann nur als verschollen gemeldet werden, wenn es vorher bereits gemeldet oder in Bergung war
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(netStatus);

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        assertThatThrownBy(()->
                nescueService.reportMissingNet(netId, "Missy", "Musterbeispiel", "+1234567")).isInstanceOf(IllegalStateException.class);
        assertThat(net.getNetStatus()).isEqualTo(netStatus);
        verifyNoInteractions(netEventDAO, personDAO);
    }

    @Test
    void resightedNetAnonymReported(){ //Kriterium: Ein Netz kannn nach einer Wiedersichtung anonym gemeldet werden
        UUID netId = UUID.randomUUID();
        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.MISSING);
        Coordinates resightedCoordinates = new Coordinates(new BigDecimal("-65"), new BigDecimal("122.1234"));

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));

        nescueService.resightNet(netId, null, null, null, resightedCoordinates);

        assertThat(net.getNetStatus()).isEqualTo(NetStatus.REPORTED);
        assertThat(net.getCoordinates()).isSameAs(resightedCoordinates);
        verifyNoInteractions(personDAO);

        verify(netEventDAO).save(argThat(netEvent ->
                netEvent.getEventStatus() == EventStatus.RESIGHT
                        && netEvent.getPerson() == null
                        && netEvent.getNet() == net
                        && netEvent.getCoordinates() == resightedCoordinates
                        && netEvent.getTimestamp() != null));
    }

    @Test
    void resightedNetSuccessfulReportedViaContactForm(){
        UUID netId = UUID.randomUUID();
        Person knownPerson = new Person("Clara", "Testfall", "+12724513124");

        Net net = new Net(new Coordinates(new BigDecimal("-65"), new BigDecimal("123")), NetSize.MEDIUM);
        net.setNetStatus(NetStatus.MISSING);
        Coordinates resightedCoordinates = new Coordinates(new BigDecimal("-65"), new BigDecimal("122.1234"));

        when(netDAO.findById(netId)).thenReturn(Optional.of(net));
        when(personDAO.findByPhoneNumber("+12724513124")).thenReturn(Optional.of(knownPerson));

        nescueService.resightNet(netId, "Clara", "Testfall", "+12724513124", resightedCoordinates);

        verify(personDAO, never()).save(any());

        verify(netEventDAO).save(argThat(netEvent ->
                netEvent.getEventStatus() == EventStatus.RESIGHT
                        && netEvent.getPerson() == knownPerson
                        && netEvent.getNet() == net
                        && netEvent.getCoordinates() == resightedCoordinates
                        && netEvent.getTimestamp() != null));
    }

    @ParameterizedTest
    @EnumSource(value = NetStatus.class, names = {"MISSING"}, mode = EnumSource.Mode.EXCLUDE)
    void resightedOnlyAfterStatusMissing(NetStatus netStatus){ //Kriterium: Ein Netz kann nur als wieder gesichtet gemeldet werden, wenn es vorher bereits verloren gemeledet war
        UUID netId = UUID.randomUUID();
        Coordinates initialCoordinates = new Coordinates(new BigDecimal("-65"), new BigDecimal("123"));
        Net net = new Net(initialCoordinates,  NetSize.MEDIUM);
        net.setNetStatus(netStatus);
        Coordinates resightedCoordinates = new Coordinates(new BigDecimal("-65"), new BigDecimal("122.1234"));
        when(netDAO.findById(netId)).thenReturn(Optional.of(net));


        assertThatThrownBy(()->
                nescueService.resightNet(netId, null, null, null, resightedCoordinates)).isInstanceOf(IllegalStateException.class);

        assertThat(net.getNetStatus()).isEqualTo(netStatus);
        assertThat(net.getCoordinates()).isSameAs(initialCoordinates);

        verifyNoInteractions(netEventDAO, personDAO);
    }
}