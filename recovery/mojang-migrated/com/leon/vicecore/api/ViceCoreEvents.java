package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

public final class ViceCoreEvents {
   public static final Event<ViceCoreEvents.InstitutionCreated> INSTITUTION_CREATED = EventFactory.createArrayBacked(
      ViceCoreEvents.InstitutionCreated.class, callbacks -> institution -> {
         for (ViceCoreEvents.InstitutionCreated callback : callbacks) {
            callback.onInstitutionCreated(institution);
         }
      }
   );
   public static final Event<ViceCoreEvents.InstitutionUpdated> INSTITUTION_UPDATED = EventFactory.createArrayBacked(
      ViceCoreEvents.InstitutionUpdated.class, callbacks -> institution -> {
         for (ViceCoreEvents.InstitutionUpdated callback : callbacks) {
            callback.onInstitutionUpdated(institution);
         }
      }
   );
   public static final Event<ViceCoreEvents.InstitutionCapabilityAdded> INSTITUTION_CAPABILITY_ADDED = EventFactory.createArrayBacked(
      ViceCoreEvents.InstitutionCapabilityAdded.class, callbacks -> (institution, capability) -> {
         for (ViceCoreEvents.InstitutionCapabilityAdded callback : callbacks) {
            callback.onInstitutionCapabilityAdded(institution, capability);
         }
      }
   );
   public static final Event<ViceCoreEvents.EmployeeAdded> EMPLOYEE_ADDED = EventFactory.createArrayBacked(
      ViceCoreEvents.EmployeeAdded.class, callbacks -> membership -> {
         for (ViceCoreEvents.EmployeeAdded callback : callbacks) {
            callback.onEmployeeAdded(membership);
         }
      }
   );
   public static final Event<ViceCoreEvents.EmployeeRemoved> EMPLOYEE_REMOVED = EventFactory.createArrayBacked(
      ViceCoreEvents.EmployeeRemoved.class, callbacks -> membership -> {
         for (ViceCoreEvents.EmployeeRemoved callback : callbacks) {
            callback.onEmployeeRemoved(membership);
         }
      }
   );
   public static final Event<ViceCoreEvents.PermissionChanged> PERMISSION_CHANGED = EventFactory.createArrayBacked(
      ViceCoreEvents.PermissionChanged.class, callbacks -> (institutionId, target, permission, granted) -> {
         for (ViceCoreEvents.PermissionChanged callback : callbacks) {
            callback.onPermissionChanged(institutionId, target, permission, granted);
         }
      }
   );
   public static final Event<ViceCoreEvents.DocumentCreated> DOCUMENT_CREATED = EventFactory.createArrayBacked(
      ViceCoreEvents.DocumentCreated.class, callbacks -> document -> {
         for (ViceCoreEvents.DocumentCreated callback : callbacks) {
            callback.onDocumentCreated(document);
         }
      }
   );
   public static final Event<ViceCoreEvents.DocumentStatusChanged> DOCUMENT_STATUS_CHANGED = EventFactory.createArrayBacked(
      ViceCoreEvents.DocumentStatusChanged.class, callbacks -> (document, oldStatus, newStatus) -> {
         for (ViceCoreEvents.DocumentStatusChanged callback : callbacks) {
            callback.onDocumentStatusChanged(document, oldStatus, newStatus);
         }
      }
   );
   public static final Event<ViceCoreEvents.AuditLogged> AUDIT_LOGGED = EventFactory.createArrayBacked(
      ViceCoreEvents.AuditLogged.class, callbacks -> record -> {
         for (ViceCoreEvents.AuditLogged callback : callbacks) {
            callback.onAuditLogged(record);
         }
      }
   );
   public static final Event<ViceCoreEvents.NotificationCreated> NOTIFICATION_CREATED = EventFactory.createArrayBacked(
      ViceCoreEvents.NotificationCreated.class, callbacks -> notification -> {
         for (ViceCoreEvents.NotificationCreated callback : callbacks) {
            callback.onNotificationCreated(notification);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryDraftCreated> TERRITORY_DRAFT_CREATED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryDraftCreated.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryDraftCreated callback : callbacks) {
            callback.onTerritoryDraftCreated(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryMarkerPlaced> TERRITORY_MARKER_PLACED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryMarkerPlaced.class, callbacks -> (territory, point) -> {
         for (ViceCoreEvents.TerritoryMarkerPlaced callback : callbacks) {
            callback.onTerritoryMarkerPlaced(territory, point);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryConfirmed> TERRITORY_CONFIRMED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryConfirmed.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryConfirmed callback : callbacks) {
            callback.onTerritoryConfirmed(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryChangeDraftCreated> TERRITORY_CHANGE_DRAFT_CREATED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryChangeDraftCreated.class, callbacks -> (territory, changeType) -> {
         for (ViceCoreEvents.TerritoryChangeDraftCreated callback : callbacks) {
            callback.onTerritoryChangeDraftCreated(territory, changeType);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryAreaAdded> TERRITORY_AREA_ADDED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryAreaAdded.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryAreaAdded callback : callbacks) {
            callback.onTerritoryAreaAdded(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryAreaRemoved> TERRITORY_AREA_REMOVED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryAreaRemoved.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryAreaRemoved callback : callbacks) {
            callback.onTerritoryAreaRemoved(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryBorderReplaced> TERRITORY_BORDER_REPLACED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryBorderReplaced.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryBorderReplaced callback : callbacks) {
            callback.onTerritoryBorderReplaced(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryDeleted> TERRITORY_DELETED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryDeleted.class, callbacks -> territory -> {
         for (ViceCoreEvents.TerritoryDeleted callback : callbacks) {
            callback.onTerritoryDeleted(territory);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryEntered> TERRITORY_ENTERED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryEntered.class, callbacks -> (playerUuid, territoryId) -> {
         for (ViceCoreEvents.TerritoryEntered callback : callbacks) {
            callback.onTerritoryEntered(playerUuid, territoryId);
         }
      }
   );
   public static final Event<ViceCoreEvents.TerritoryExited> TERRITORY_EXITED = EventFactory.createArrayBacked(
      ViceCoreEvents.TerritoryExited.class, callbacks -> (playerUuid, territoryId) -> {
         for (ViceCoreEvents.TerritoryExited callback : callbacks) {
            callback.onTerritoryExited(playerUuid, territoryId);
         }
      }
   );

   private ViceCoreEvents() {
   }

   public interface AuditLogged {
      void onAuditLogged(ViceCoreState.AuditRecord var1);
   }

   public interface DocumentCreated {
      void onDocumentCreated(ViceCoreState.DocumentRecord var1);
   }

   public interface DocumentStatusChanged {
      void onDocumentStatusChanged(ViceCoreState.DocumentRecord var1, ViceCoreState.DocumentStatus var2, ViceCoreState.DocumentStatus var3);
   }

   public interface EmployeeAdded {
      void onEmployeeAdded(ViceCoreState.Membership var1);
   }

   public interface EmployeeRemoved {
      void onEmployeeRemoved(ViceCoreState.Membership var1);
   }

   public interface InstitutionCapabilityAdded {
      void onInstitutionCapabilityAdded(ViceCoreState.Institution var1, String var2);
   }

   public interface InstitutionCreated {
      void onInstitutionCreated(ViceCoreState.Institution var1);
   }

   public interface InstitutionUpdated {
      void onInstitutionUpdated(ViceCoreState.Institution var1);
   }

   public interface NotificationCreated {
      void onNotificationCreated(ViceCoreState.ViceNotification var1);
   }

   public interface PermissionChanged {
      void onPermissionChanged(String var1, String var2, String var3, boolean var4);
   }

   public interface TerritoryAreaAdded {
      void onTerritoryAreaAdded(ViceCoreState.Territory var1);
   }

   public interface TerritoryAreaRemoved {
      void onTerritoryAreaRemoved(ViceCoreState.Territory var1);
   }

   public interface TerritoryBorderReplaced {
      void onTerritoryBorderReplaced(ViceCoreState.Territory var1);
   }

   public interface TerritoryChangeDraftCreated {
      void onTerritoryChangeDraftCreated(ViceCoreState.Territory var1, ViceCoreState.TerritoryChangeType var2);
   }

   public interface TerritoryConfirmed {
      void onTerritoryConfirmed(ViceCoreState.Territory var1);
   }

   public interface TerritoryDeleted {
      void onTerritoryDeleted(ViceCoreState.Territory var1);
   }

   public interface TerritoryDraftCreated {
      void onTerritoryDraftCreated(ViceCoreState.Territory var1);
   }

   public interface TerritoryEntered {
      void onTerritoryEntered(String var1, String var2);
   }

   public interface TerritoryExited {
      void onTerritoryExited(String var1, String var2);
   }

   public interface TerritoryMarkerPlaced {
      void onTerritoryMarkerPlaced(ViceCoreState.Territory var1, ViceCoreState.XZPoint var2);
   }
}
