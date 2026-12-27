package ru.otus.teremapp;

import org.springframework.jdbc.core.simple.JdbcClient;
import ru.otus.teremapp.model.Role;

import javax.sql.DataSource;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Inserts fixture rows with plain SQL so that tests do not depend on the entity mapping under test.
 */
public class TestData {

    private final JdbcClient jdbc;

    public TestData(DataSource dataSource) {
        this.jdbc = JdbcClient.create(dataSource);
    }

    public long user(String email, Role role) {
        return user(email, role, "hash");
    }

    public long user(String email, Role role, String passwordHash) {
        return jdbc.sql("""
                        insert into users (full_name, email, password_hash, role)
                        values (:fullName, :email, :passwordHash, :role) returning id""")
                .param("fullName", "User " + email)
                .param("email", email)
                .param("passwordHash", passwordHash)
                .param("role", role.name())
                .query(Long.class)
                .single();
    }

    public long house(String address, long managerId) {
        return jdbc.sql("insert into houses (address, manager_id) values (:address, :managerId) returning id")
                .param("address", address)
                .param("managerId", managerId)
                .query(Long.class)
                .single();
    }

    public long apartment(long houseId, int number, long ownerId) {
        return jdbc.sql("""
                        insert into apartments (house_id, number, owner_id)
                        values (:houseId, :number, :ownerId) returning id""")
                .param("houseId", houseId)
                .param("number", number)
                .param("ownerId", ownerId)
                .query(Long.class)
                .single();
    }

    public long provider(String name) {
        return jdbc.sql("insert into providers (name) values (:name) returning id")
                .param("name", name)
                .query(Long.class)
                .single();
    }

    public long provider(String name, String phone, String email) {
        return jdbc.sql("insert into providers (name, phone, email) values (:name, :phone, :email) returning id")
                .param("name", name)
                .param("phone", phone)
                .param("email", email)
                .query(Long.class)
                .single();
    }

    public long apartmentAccess(long apartmentId, long userId, long grantedBy, Instant expiresAt) {
        return jdbc.sql("""
                        insert into apartment_access (apartment_id, user_id, granted_by, granted_at, expires_at)
                        values (:apartmentId, :userId, :grantedBy, now(), :expiresAt) returning id""")
                .param("apartmentId", apartmentId)
                .param("userId", userId)
                .param("grantedBy", grantedBy)
                .param("expiresAt", expiresAt.atOffset(ZoneOffset.UTC))
                .query(Long.class)
                .single();
    }

    public long houseConnection(long houseId, String serviceName, long providerId) {
        return jdbc.sql("""
                        insert into connections (house_id, service_name, provider_id)
                        values (:houseId, :serviceName, :providerId) returning id""")
                .param("houseId", houseId)
                .param("serviceName", serviceName)
                .param("providerId", providerId)
                .query(Long.class)
                .single();
    }

    public long apartmentConnection(long apartmentId, String serviceName, long providerId) {
        return jdbc.sql("""
                        insert into connections (apartment_id, service_name, provider_id)
                        values (:apartmentId, :serviceName, :providerId) returning id""")
                .param("apartmentId", apartmentId)
                .param("serviceName", serviceName)
                .param("providerId", providerId)
                .query(Long.class)
                .single();
    }
}
