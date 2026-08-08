package com.zja.dao;

import com.zja.util.DataSourceUtil;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.List;

/**
 * Common JDBC operations used by the DAO implementations.
 */
public class BaseDAO {
    public boolean executeUpdate(String sql, Object... params) throws Exception {
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            setParameters(preparedStatement, params);
            return preparedStatement.executeUpdate() > 0;
        }
    }

    public <T> List<T> executeQuery(Class<T> clazz, String sql, Object... params) throws Exception {
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            setParameters(preparedStatement, params);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                ResultSetMetaData metaData = resultSet.getMetaData();
                int columnCount = metaData.getColumnCount();
                List<T> list = new ArrayList<>();

                while (resultSet.next()) {
                    T item = clazz.getDeclaredConstructor().newInstance();
                    for (int i = 1; i <= columnCount; i++) {
                        Object value = resultSet.getObject(i);
                        String fieldName = metaData.getColumnLabel(i);
                        Field field = clazz.getDeclaredField(fieldName);
                        field.setAccessible(true);
                        field.set(item, value);
                    }
                    list.add(item);
                }
                return list;
            }
        }
    }

    public <T> T executeQueryBean(Class<T> clazz, String sql, Object... params) throws Exception {
        List<T> list = executeQuery(clazz, sql, params);
        return list.isEmpty() ? null : list.get(0);
    }

    protected Object executeScalar(String sql, Object... params) throws Exception {
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            setParameters(preparedStatement, params);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next() ? resultSet.getObject(1) : null;
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <T> List<T> executeQueryColumn(String sql, Object... params) throws Exception {
        try (Connection connection = DataSourceUtil.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            setParameters(preparedStatement, params);

            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                List<T> resultList = new ArrayList<>();
                while (resultSet.next()) {
                    resultList.add((T) resultSet.getObject(1));
                }
                return resultList;
            }
        }
    }

    private void setParameters(PreparedStatement preparedStatement, Object... params) throws Exception {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            preparedStatement.setObject(i + 1, params[i]);
        }
    }
}
