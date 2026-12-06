package pu.fmi.modelrent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class JobServiceTest {

    private JobService jobService;
    private ModelRepository modelRepository;
    private PriceCalculator priceCalculator;

    @BeforeEach
    void setUp(){
        modelRepository = new ModelRepository();
        priceCalculator = new PriceCalculator();

        jobService = new JobService(modelRepository, priceCalculator);
    }

    @Test
    void testThatStudentCanCreateJobWith_10_000_tokens(){

        Client client = new Client(
                "Tsvetan Ivanov",
                Role.STUDENT
        );

        Job job = jobService.submitJob(client,
                "maritsa-small-1",
                10_000
        );

        BigDecimal expectedPrice = new BigDecimal("0.50");

        assertEquals(JobStatus.QUEUED, job.getStatus());
        assertEquals(10_000, job.getTokens());
        assertEquals("maritsa-small-1", job.getModel().getName());
        assertEquals(Role.STUDENT, job.getClient().getRole());

        assertEquals(0, expectedPrice.compareTo(job.getPrice()));
    }

    @Test
    void testThatStudentCannotUseLargeModel(){

        Client client = new Client(
                "Tsvetan Ivanov",
                Role.STUDENT);

        Executable task = () -> jobService.submitJob(client,
                "rodopi-large-1",
                10_000);

        ModelRentException exception = assertThrowsExactly(
                ModelRentException.class,
                task
        );

        assertEquals(
                "Role does not allow this model",
                exception.getMessage()
        );
    }

    // ==================== HOMEWORK 1 ====================

    @Test
    @DisplayName("Тест 4: Хвърля грешка при надвишена месечна квота на студент")
    void testThatStudentCannotExceedMonthlyQuota() {
        Client student = new Client("Vasil Bozhkov", Role.STUDENT);
        student.addUsedTokens(150_000);

        Executable task = () -> jobService.submitJob(student, "maritsa-small-1", 60_000);

        ModelRentException exception = assertThrowsExactly(
                ModelRentException.class,
                task
        );

        assertEquals("Monthly quota exceeded", exception.getMessage());
    }

    @Test
    @DisplayName("Тест 5: Хвърля грешка при опит за стартиране на задача върху зает модел")
    void testCannotStartJobWhenModelIsBusy() {
        Client client = new Client("Vasil Bozhkov", Role.STUDENT);
        Job firstJob = jobService.submitJob(client, "trakia-medium-1", 10_000);
        Job secondJob = jobService.submitJob(client, "trakia-medium-1", 20_000);

        jobService.startJob(firstJob.getId());

        Executable task = () -> jobService.startJob(secondJob.getId());

        ModelRentException exception = assertThrowsExactly(
                ModelRentException.class,
                task
        );

        assertEquals("Model is busy", exception.getMessage());
    }
}