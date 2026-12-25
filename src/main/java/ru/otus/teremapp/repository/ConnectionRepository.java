package ru.otus.teremapp.repository;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.model.Connection;

import java.util.List;

public interface ConnectionRepository extends ListCrudRepository<Connection, Long> {

    @Query("""
            select c.id, c.service_name, p.name as provider_name,
                   p.phone as provider_phone, p.email as provider_email, 'HOUSE' as level
            from connections c
            join providers p on p.id = c.provider_id
            where c.house_id = :houseId
            """)
    List<ConnectionResponse> findByHouse(Long houseId);

    @Query("""
            select c.id, c.service_name, p.name as provider_name,
                   p.phone as provider_phone, p.email as provider_email,
                   case when c.house_id is null then 'APARTMENT' else 'HOUSE' end as level
            from connections c
            join providers p on p.id = c.provider_id
            where c.apartment_id = :apartmentId
               or c.house_id = (select house_id from apartments where id = :apartmentId)
            """)
    List<ConnectionResponse> findByApartmentWithHouse(Long apartmentId);

    boolean existsByApartmentIdAndServiceName(Long apartmentId, String serviceName);

    boolean existsByHouseIdAndServiceName(Long houseId, String serviceName);
}
