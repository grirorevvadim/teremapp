package ru.otus.teremapp.repository;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.model.ApartmentAccess;

import java.util.List;
import java.util.Optional;

public interface ApartmentAccessRepository extends ListCrudRepository<ApartmentAccess, Long> {
    @Query("""
            select exists(select 1 from apartment_access
                          where apartment_id = :apartmentId and user_id = :userId
                            and (expires_at is null or expires_at > now()))
            """)
    boolean hasActiveAccess(Long apartmentId, Long userId);

    @Query("""
            select exists(select 1 from apartment_access aa
                          join apartments a on a.id = aa.apartment_id
                          where a.house_id = :houseId and aa.user_id = :userId
                            and (aa.expires_at is null or aa.expires_at > now()))
            """)
    boolean isTenantInHouse(Long houseId, Long userId);

    boolean existsByApartmentIdAndUserId(Long apartmentId, Long userId);

    long deleteByApartmentIdAndUserId(Long apartmentId, Long userId);

    List<ApartmentAccess> findByApartmentId(Long apartmentId);

    Optional<ApartmentAccess> findByApartmentIdAndUserId(Long apartmentId, Long userId);

    @Query("""
    select aa.user_id, u.full_name, u.email, aa.granted_at, aa.expires_at
    from apartment_access aa
    join users u on u.id = aa.user_id
    where aa.apartment_id = :apartmentId
    order by aa.granted_at
    """)
    List<ApartmentAccessResponse> findTenantViews(Long apartmentId);
}
