package com.musclefocus.backend.controller;

import com.musclefocus.backend.model.Lead;
import com.musclefocus.backend.repository.LeadRepository;
import com.musclefocus.backend.service.EmailNotificationService;
import com.musclefocus.backend.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.CannotCreateTransactionException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LeadControllerTest {
    private final LeadRepository leads = mock(LeadRepository.class);
    private final EmailNotificationService emails = mock(EmailNotificationService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new LeadController(leads, mock(PaymentService.class), emails)).build();

    @Test
    void databaseOutageReturns503WithoutSendingANotification() throws Exception {
        when(leads.save(any(Lead.class))).thenThrow(new CannotCreateTransactionException("unavailable"));
        mvc.perform(post("/api/leads").contentType(MediaType.APPLICATION_JSON).content("{\"payNow\":false}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("DATABASE_UNAVAILABLE"));
        verifyNoInteractions(emails);
    }

    @Test
    void successfulSaveReturnsTheAssignedIdAndNotifiesTheCoach() throws Exception {
        Lead saved = new Lead();
        saved.setId(123L);
        when(leads.save(any(Lead.class))).thenReturn(saved);
        mvc.perform(post("/api/leads").contentType(MediaType.APPLICATION_JSON).content("{\"payNow\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(123));
        verify(emails).sendEmailNotification(saved);
    }
}
