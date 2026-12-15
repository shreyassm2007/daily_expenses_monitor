package dao;

import exception.DatabaseException;
import model.User;

/**
 * Data Access Object interface for User operations.
 */
public interface UserDAO extends CrudDAO<User> {

    User findByUsername(String username) throws DatabaseException;

    User findByEmail(String email) throws DatabaseException;

    boolean existsByUsername(String username) throws DatabaseException;

    boolean existsByEmail(String email) throws DatabaseException;
}
