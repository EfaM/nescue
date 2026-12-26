package com.sheasepherd.nescue.controller;

import com.sheasepherd.nescue.NescueService;
import com.sheasepherd.nescue.controller.form.*;
import com.sheasepherd.nescue.exception.NetNotFoundException;
import com.sheasepherd.nescue.exception.WrongPhoneNumberException;
import com.sheasepherd.nescue.model.Coordinates;
import com.sheasepherd.nescue.model.Net;
import com.sheasepherd.nescue.model.NetSize;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;
import java.util.UUID;

@Controller
public class NetListController {
    private final NescueService nescueService;

    public NetListController(NescueService nescueService){

        this.nescueService = nescueService;
    }

    @GetMapping("/ghost-nets")
    public String showAssignForm(Model model) {
        addNetInfos(model);
        model.addAttribute("sizeItemLetter", NetSize.values());
        return "ghost-nets";
    }
    private void addNetInfos(Model model){
        List<Net> nets = nescueService.getNetsList();

        if(!model.containsAttribute("assignForm")) model.addAttribute("assignForm", new AssignForm());
        if(!model.containsAttribute("recoveredForm")) model.addAttribute("recoveredForm", new RecoveredForm());
        if(!model.containsAttribute("unassignForm")) model.addAttribute("unassignForm", new UnassignForm());
        if(!model.containsAttribute("missingForm")) model.addAttribute("missingForm", new MissingForm());
        if(!model.containsAttribute("resightForm")) model.addAttribute("resightForm", new ResightForm());

        model.addAttribute("nets", nets);
        model.addAttribute("pointer", nets.stream().map(NetPointer::from).toList());
    }

    @PostMapping("/ghost-nets/{id}/assign")
    public String submitAssignment(@PathVariable UUID id, @Valid @ModelAttribute AssignForm assignForm, BindingResult result, Model model){

        if(result.hasErrors()){
            addNetInfos(model);
            model.addAttribute("assignedNetId", id);
            return "ghost-nets";
        }

        try {
            nescueService.assignNet(assignForm.getFirstname(), assignForm.getLastname(), assignForm.getPhoneNumber(), id);
        }catch (NetNotFoundException e){
            return "redirect:/ghost-nets?netNotFound";
        }catch (IllegalStateException e){
            return "redirect:/ghost-nets?alreadyAssigned";
        }
        return "redirect:/ghost-nets?success";
    }

    @PostMapping("/ghost-nets/{id}/recover")
    public String submitRecover (@PathVariable UUID id, @Valid @ModelAttribute RecoveredForm recoveredForm, BindingResult result, Model model) {

        if (result.hasErrors()) {
            addNetInfos(model);
            model.addAttribute("recoverNetId", id);
            return "ghost-nets";
        }

        try {
            nescueService.recoverNet(id, recoveredForm.getPhoneNumber());
            return "redirect:/ghost-nets?recovered";
        } catch (NetNotFoundException e) {
            return "redirect:/ghost-nets?netNotFound";
        } catch (IllegalStateException e) {
            return "redirect:/ghost-nets?invalidStatus";
        } catch (WrongPhoneNumberException e) {
            result.rejectValue("phoneNumber", "wrongPhoneNumber", "Die Telefonnummer passt nicht zum gewählten Geisternetz");
        }

        addNetInfos(model);
        model.addAttribute("recoverNetId", id);
        return "ghost-nets";
    }

    @PostMapping("/ghost-nets/{id}/unassign")
    public String submitUnassign (@PathVariable UUID id, @Valid @ModelAttribute UnassignForm unassignForm, BindingResult result, Model model){

        if (!result.hasErrors()) {
            try {
                nescueService.unassignNet(id, unassignForm.getPhoneNumber());
                return "redirect:/ghost-nets?unassign";
            } catch (NetNotFoundException e) {
                return "redirect:/ghost-nets?netNotFound";
            } catch (IllegalStateException e) {
                return "redirect:/ghost-nets?invalidStatus";
            } catch (WrongPhoneNumberException e) {
                result.rejectValue("phoneNumber", "wrongPhoneNumber", "Die Telefonnummer passt nicht zum gewählten Geisternetz");
            }
        }

        addNetInfos(model);
        model.addAttribute("unassignNetId", id);
        return "ghost-nets";
    }

    @PostMapping("/ghost-nets/{id}/missing")
    public String submitMissing (@PathVariable UUID id, @Valid @ModelAttribute MissingForm missingForm, BindingResult result, Model model){

        if (!result.hasErrors()) {
            try {
                nescueService.reportMissingNet(id, missingForm.getFirstname(), missingForm.getLastname(), missingForm.getPhoneNumber());
                return "redirect:/ghost-nets?missing";
            } catch (NetNotFoundException e) {
                return "redirect:/ghost-nets?netNotFound";
            } catch (IllegalStateException e) {
                return "redirect:/ghost-nets?invalidStatus";
            }
        }

        addNetInfos(model);
        model.addAttribute("missingNetId", id);
        return "/ghost-nets";
    }

    @PostMapping("/ghost-nets/{id}/resight")
    public String submitResight (@PathVariable UUID id, @Valid @ModelAttribute ResightForm resightForm, BindingResult result, Model model){

        if (!result.hasErrors()) {
            try {
                nescueService.resightNet(id, resightForm.getFirstname(), resightForm.getLastname(), resightForm.getPhoneNumber(), new Coordinates(resightForm.getLatitude(), resightForm.getLongitude()));
                return "redirect:/ghost-nets?resighted";
            } catch (NetNotFoundException e) {
                return "redirect:/ghost-nets?netNotFound";
            } catch (IllegalStateException e) {
                return "redirect:/ghost-nets?invalidStatus";
            }
        }

        addNetInfos(model);
        model.addAttribute("resightNetId", id);
        return "/ghost-nets";
    }

}