package com.example.model

enum class StaffRole(
    val label: String,
    val description: String
) {
    ADMIN("Admin / Owner", "Full access to billing, samples, results, doctors, cashbook, staff & settings"),
    RECEPTION("Reception", "Register patients, collect fees, print bills, view/share ready reports & cashbook"),
    PHLEBOTOMIST("Phlebotomist", "Collect samples, manage phlebotomy queue, tubes & lab stock"),
    PATHOLOGIST("Pathologist", "Enter & verify test results, auto-calculations, A4 reports & test master");

    val canRegisterAndBill: Boolean get() = this == ADMIN || this == RECEPTION
    val canEnterResults: Boolean get() = this == ADMIN || this == PATHOLOGIST
    val canEditTestMaster: Boolean get() = this == ADMIN || this == PATHOLOGIST
    val canManageInventory: Boolean get() = this == ADMIN || this == PHLEBOTOMIST || this == PATHOLOGIST
    val canManageCashbook: Boolean get() = this == ADMIN || this == RECEPTION
    val canManageDoctors: Boolean get() = this == ADMIN || this == RECEPTION
    val canSettleCommissions: Boolean get() = this == ADMIN
    val canManageStaffAndSettings: Boolean get() = this == ADMIN
    val canDeleteMasterRecords: Boolean get() = this == ADMIN

    fun canAdvanceTo(target: SampleStatus): Boolean = when (this) {
        ADMIN -> true
        PHLEBOTOMIST -> target == SampleStatus.SAMPLE_COLLECTED || target == SampleStatus.IN_PROCESS
        PATHOLOGIST -> target == SampleStatus.IN_PROCESS || target == SampleStatus.REPORT_READY || target == SampleStatus.DELIVERED
        RECEPTION -> target == SampleStatus.DELIVERED
    }

    companion object {
        fun fromString(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: RECEPTION
    }
}

data class UserMembership(
    val userId: String = "",
    val activeLabId: String = "",
    val email: String = "",
    val displayName: String = ""
)

data class LabWorkspace(
    val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val settings: LabSettings = LabSettings()
)

data class StaffMember(
    val userId: String = "",
    val labId: String = "",
    val memberUids: List<String> = emptyList(),
    val email: String = "",
    val displayName: String = "",
    val role: StaffRole = StaffRole.RECEPTION,
    val active: Boolean = true
)

data class LabInvite(
    val id: String = "",
    val labId: String = "",
    val labName: String = "",
    val inviteEmail: String = "",
    val role: StaffRole = StaffRole.RECEPTION,
    val invitedByUid: String = "",
    val status: String = "PENDING"
)
