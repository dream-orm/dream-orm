package com.dream.tests.framework;

import com.dream.boot.bean.ConfigurationBean;
import com.dream.system.config.Configuration;
import com.dream.tests.fixtures.db.Account;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FrameworkConfigurationBeanTest {

    @Test
    void springConfigurationBeanScansTablesAndReturnsAConfiguration() {
        ConfigurationBean bean = new ConfigurationBean(
                Collections.singletonList(Account.class.getPackage().getName()),
                Collections.emptyList()
        );
        DefaultListableBeanFactory registry = new DefaultListableBeanFactory();

        bean.postProcessBeanDefinitionRegistry(registry);
        Configuration configuration = bean.getObject();

        assertSame(Configuration.class, bean.getObjectType());
        assertNotNull(configuration.getMapperFactory());
        assertNotNull(configuration.getTableFactory());
        assertNotNull(configuration.getTableFactory().getTableInfo("account"));
        assertEquals(0, registry.getBeanDefinitionCount());
    }

    @Test
    void springConfigurationBeanReadsIndexedEnvironmentPackages() {
        StandardEnvironment environment = new StandardEnvironment();
        Map<String, Object> values = new HashMap<>();
        values.put("dream.tablePackages[0]", Account.class.getPackage().getName());
        values.put("dream.mapperPackages[0]", "com.dream.tests.empty");
        environment.getPropertySources().addFirst(new MapPropertySource("test", values));
        ConfigurationBean bean = new ConfigurationBean();
        bean.setEnvironment(environment);
        DefaultListableBeanFactory registry = new DefaultListableBeanFactory();

        bean.postProcessBeanDefinitionRegistry(registry);

        assertNotNull(bean.getObject().getTableFactory().getTableInfo("account"));
        assertEquals(0, registry.getBeanDefinitionCount());
    }

    @Test
    void solonConfigurationBeanAccumulatesPackagesAndScansTables() {
        com.dream.solon.bean.ConfigurationBean bean =
                new com.dream.solon.bean.ConfigurationBean();
        bean.addTablePackages(null);
        bean.addMapperPackages(null);
        bean.addTablePackages(Collections.singletonList(Account.class.getPackage().getName()));

        Configuration configuration = bean.getObject();

        assertNotNull(configuration.getMapperFactory());
        assertNotNull(configuration.getTableFactory());
        assertNotNull(configuration.getTableFactory().getTableInfo("account"));
        assertTrue(configuration.getTableFactory().tableInfos().size() >= 1);
        assertNull(configuration.getTableFactory().getTableInfo("missing"));
    }
}
