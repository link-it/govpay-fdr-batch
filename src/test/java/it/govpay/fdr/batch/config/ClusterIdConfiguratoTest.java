package it.govpay.fdr.batch.config;

import static it.govpay.fdr.batch.config.ClusterIdTestSupport.clusterIdDelReader;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import it.govpay.common.batch.metrics.BatchMetricsNodo;
import it.govpay.common.batch.runner.JobExecutionHelper;
import it.govpay.fdr.batch.GovpayFdrBatchApplication;
import it.govpay.fdr.batch.filesystem.FdrFileSystemReader;
import it.govpay.fdr.batch.gde.mapper.EventoFdrMapper;

/**
 * Con {@code govpay.batch.cluster-id} tutti i componenti usano il cluster-id configurato.
 */
@SpringBootTest(classes = GovpayFdrBatchApplication.class)
@ActiveProfiles("test")
@TestPropertySource(properties = "govpay.batch.cluster-id=nodo-1")
class ClusterIdConfiguratoTest {

    @Autowired
    private JobExecutionHelper jobExecutionHelper;

    @Autowired
    private EventoFdrMapper eventoFdrMapper;

    @Autowired
    private FdrFileSystemReader fdrFileSystemReader;

    @Autowired
    private BatchMetricsNodo batchMetricsNodo;

    @Test
    void usaIlClusterIdConfigurato() throws Exception {
        assertThat(jobExecutionHelper.getClusterId()).isEqualTo("nodo-1");
        assertThat(ReflectionTestUtils.getField(eventoFdrMapper, "clusterId")).isEqualTo("nodo-1");
        assertThat(clusterIdDelReader(fdrFileSystemReader)).isEqualTo("nodo-1");
        assertThat(batchMetricsNodo.valore()).isEqualTo("nodo-1");
        assertThat(batchMetricsNodo.fonte()).isEqualTo(BatchMetricsNodo.PROPERTY_CLUSTER_ID);
    }
}
