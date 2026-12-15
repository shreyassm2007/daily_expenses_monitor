package dao;

import exception.DatabaseException;

/**
 * Generic DAO interface demonstrating Abstraction in Java.
 */
public interface CrudDAO<T> {

    T save(T entity) throws DatabaseException;

    T findById(long id) throws DatabaseException;
}
