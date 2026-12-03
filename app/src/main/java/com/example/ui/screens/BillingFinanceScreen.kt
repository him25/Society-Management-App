package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.data.model.FinanceType
import com.example.data.model.MessageTargetType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingFinanceScreen(
    permissions: RolePermissionEntity,
    heads: List<MaintenanceHeadEntity>,
    bills: List<MaintenanceBillEntity>,
    transactions: List<FinanceTransactionEntity>,
    workers: List<WorkerEntity>,
    salaries: List<SalaryPaymentEntity>,
    onGenerateBills: (String, String) -> Unit,
    onRecordPayment: (MaintenanceBillEntity, Double, String, Double) -> Unit,
    onSaveHead: (MaintenanceHeadEntity) -> Unit,
    onLogReminder: (MessageTargetType, String, String, String, String, String) -> Unit,
    onAddTransaction: (FinanceType, String, String, Double, String, Double, String) -> Unit,
    onDecideExpense: (FinanceTransactionEntity, Boolean) -> Unit,
    onSaveWorker: (WorkerEntity) -> Unit,
    onArchiveWorker: (WorkerEntity) -> Unit,
    onPaySalary: (WorkerEntity, String, Double, Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Billing", "Society Finance", "Staff & Pay")

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("finance_subtab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> BillingSection(
                permissions = permissions,
                heads = heads,
                bills = bills,
                onGenerateBills = onGenerateBills,
                onRecordPayment = onRecordPayment,
                onSaveHead = onSaveHead,
                onLogReminder = onLogReminder
            )
            1 -> FinanceSection(
                permissions = permissions,
                transactions = transactions,
                onAddTransaction = onAddTransaction,
                onDecideExpense = onDecideExpense
            )
            else -> WorkersSection(
                permissions = permissions,
                workers = workers,
                salaries = salaries,
                onSaveWorker = onSaveWorker,
                onArchiveWorker = onArchiveWorker,
                onPaySalary = onPaySalary
            )
        }
    }
}
