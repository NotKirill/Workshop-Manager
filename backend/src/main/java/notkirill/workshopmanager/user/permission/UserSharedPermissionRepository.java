package notkirill.workshopmanager.user.permission;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserSharedPermissionRepository extends JpaRepository<UserSharedPermission, UserSharedPermission.CompositeId> {
}