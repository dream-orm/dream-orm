package com.dream.drive.factory;

import com.dream.system.datasource.DataSourceFactory;

import javax.sql.DataSource;

/**
 * 驱动数据源工厂。
 * 对调用方已创建好的 JDBC DataSource 做简单持有与提供；数据源的连接池创建由上层驱动或集成框架负责。
 */
public class DriveDataSourceFactory implements DataSourceFactory {
    private DataSource dataSource;

    public DriveDataSourceFactory(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public DataSource getDataSource() {
        return dataSource;
    }
}
