package it.govpay.fdr.batch.controller;

import java.time.ZoneId;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import it.govpay.common.batch.controller.AbstractBatchController;
import it.govpay.common.batch.dto.BatchStatusInfo;
import it.govpay.common.batch.dto.LastExecutionInfo;
import it.govpay.common.batch.dto.NextExecutionInfo;
import it.govpay.common.batch.runner.JobExecutionHelper;
import it.govpay.fdr.batch.Costanti;
import it.govpay.fdr.batch.service.FdrApiService;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller REST per l'esecuzione manuale e il monitoraggio dei job batch.
 */
@Slf4j
@RestController
@RequestMapping("/api/batch")
public class BatchController extends AbstractBatchController {

    static final String PROPERTY_SCHEDULER_INTERVAL = "scheduler.fdrAcquisitionJob.fixedDelayString";
    static final long DEFAULT_SCHEDULER_INTERVAL_MILLIS = 7200000L;

    private final Job fdrAcquisitionJob;
    private final FdrApiService fdrApiService;

    public BatchController(
            JobExecutionHelper jobExecutionHelper,
            JobRepository jobRepository,
            @Qualifier("fdrAcquisitionJob") Job fdrAcquisitionJob,
            FdrApiService fdrApiService,
            Environment environment,
            ZoneId applicationZoneId,
            EntityManager entityManager) {
        super(jobExecutionHelper, jobRepository, environment, applicationZoneId,
                schedulerIntervalMillis(environment), entityManager);
        this.fdrAcquisitionJob = fdrAcquisitionJob;
        this.fdrApiService = fdrApiService;
    }

    /** Intervallo dello scheduler, letto dall'Environment per non aggiungere un parametro al costruttore. */
    private static long schedulerIntervalMillis(Environment environment) {
        return environment.getProperty(PROPERTY_SCHEDULER_INTERVAL, Long.class, DEFAULT_SCHEDULER_INTERVAL_MILLIS);
    }

    @Override
    protected Job getJob() {
        return fdrAcquisitionJob;
    }

    @Override
    protected String getJobName() {
        return Costanti.FDR_ACQUISITION_JOB_NAME;
    }

    @Override
    protected String getDisplayName() {
        return "GovPay FDR Batch";
    }

    @Override
    protected String getDescription() {
        return "Acquisizione automatica dei Flussi di Rendicontazione (FDR) da pagoPA tramite API REST: il "
                + "sistema scarica, processa e riconcilia i flussi con i pagamenti esistenti.";
    }

    @GetMapping("/run")
    public ResponseEntity<Object> eseguiJobEndpoint(
            @RequestParam(name = "force", required = false, defaultValue = "false") boolean force) {
        return eseguiJob(force);
    }

    @GetMapping("/status")
    public ResponseEntity<BatchStatusInfo> getStatusEndpoint() {
        return getStatus();
    }

    @GetMapping("/lastExecution")
    public ResponseEntity<LastExecutionInfo> getLastExecutionEndpoint() {
        return getLastExecution();
    }

    @GetMapping("/nextExecution")
    public ResponseEntity<NextExecutionInfo> getNextExecutionEndpoint() {
        return getNextExecution();
    }

    @Override
    protected ResponseEntity<String> clearCache() {
        fdrApiService.clearCache();
        return ResponseEntity.ok("Cache connettori svuotata");
    }
}
