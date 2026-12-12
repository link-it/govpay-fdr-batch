package it.govpay.fdr.batch.config;

import static it.govpay.fdr.batch.config.ClusterIdTestSupport.clusterIdDelReader;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import it.govpay.common.batch.config.ClusterIdPredefinito;
import it.govpay.common.batch.metrics.BatchMetricsNodo;
import it.govpay.common.batch.runner.JobExecutionHelper;
import it.govpay.fdr.batch.GovpayFdrBatchApplication;
import it.govpay.fdr.batch.filesystem.FdrFileSystemReader;
import it.govpay.fdr.batch.gde.mapper.EventoFdrMapper;

/**
 * Senza {@code govpay.batch.cluster-id} tutti i componenti usano il cluster-id predefinito del nodo.
 */
@SpringBootTest(classes = GovpayFdrBatchApplication.class)
@ActiveProfiles("test")
class ClusterIdPredefinitoTest {

    @Autowired
    private JobExecutionHelper jobExecutionHelper;

    @Autowired
    private EventoFdrMapper eventoFdrMapper;

    @Autowired
    private FdrFileSystemReader fdrFileSystemReader;

    @Autowired
    private BatchMetricsNodo batchMetricsNodo;

    @Test
    void usaIlClusterIdPredefinitoDelNodo() throws Exception {
        String atteso = ClusterIdPredefinito.valore();

        assertThat(jobExecutionHelper.getClusterId()).isEqualTo(atteso);
        assertThat(ReflectionTestUtils.getField(eventoFdrMapper, "clusterId")).isEqualTo(atteso);
        assertThat(clusterIdDelReader(fdrFileSystemReader)).isEqualTo(atteso);
        assertThat(batchMetricsNodo.valore()).isEqualTo(atteso);
    }
}
