package in.preptoplaced.repository;

import in.preptoplaced.entity.StudentAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AccountRepository extends Repository<StudentAccount, UUID> {
    Optional<StudentAccount> findByEmail(String email);
    Optional<StudentAccount> findById(UUID id);
}
