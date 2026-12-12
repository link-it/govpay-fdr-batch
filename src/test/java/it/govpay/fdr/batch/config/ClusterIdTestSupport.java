package it.govpay.fdr.batch.config;

import org.springframework.batch.test.MetaDataInstanceFactory;
import org.springframework.batch.test.StepScopeTestUtils;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import it.govpay.fdr.batch.filesystem.FdrFileSystemReader;

/**
 * Supporto per i test che verificano che il cluster-id del nodo sia lo stesso per il
 * {@code JobExecutionHelper}, per gli eventi del GDE, per la presa in carico dei file
 * ({@link FdrFileSystemReader}) e per il tag {@code nodo} delle metriche
 * (govpay-common#35, #36): vedi {@link ClusterIdPredefinitoTest} e {@link ClusterIdConfiguratoTest}.
 */
final class ClusterIdTestSupport {

    private ClusterIdTestSupport() {
    }

    /** Il reader e' {@code @StepScope}: il valore si legge dal bean reale dentro uno step. */
    static Object clusterIdDelReader(FdrFileSystemReader reader) throws Exception {
        return StepScopeTestUtils.doInStepScope(MetaDataInstanceFactory.createStepExecution(),
                () -> {
                    Object target = AopTestUtils.getUltimateTargetObject(reader);
                    return ReflectionTestUtils.getField(target, "clusterId");
                });
    }
}
