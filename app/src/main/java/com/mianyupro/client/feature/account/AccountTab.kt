package com.mianyupro.client.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mianyupro.client.feature.commerce.PayScreen
import com.mianyupro.client.feature.content.ContentEntry
import com.mianyupro.client.feature.content.ContentFlow
import com.mianyupro.client.feature.content.FileDownloadScreen

private sealed interface AccountDest {
    data object Home : AccountDest
    data object Profile : AccountDest
    data object Security : AccountDest
    data object Password : AccountDest
    data object Phone : AccountDest
    data object Email : AccountDest
    data object OperatePassword : AccountDest
    data object Balance : AccountDest
    data object Withdraw : AccountDest
    data object Recharge : AccountDest
    data class RechargePay(val orderId: Long) : AccountDest
    data object CreditRecords : AccountDest
    data object TrafficWarning : AccountDest
    data object ApiKeys : AccountDest
    data object SshKeys : AccountDest
    data object Transactions : AccountDest
    data object Logs : AccountDest
    data object Files : AccountDest
    data object Feedback : AccountDest
    data object Consult : AccountDest
    data class Content(val entry: ContentEntry) : AccountDest
}

@Composable
fun AccountTab() {
    var dest by remember { mutableStateOf<AccountDest>(AccountDest.Home) }

    BackHandler(enabled = dest != AccountDest.Home) {
        dest = when (dest) {
            is AccountDest.Password,
            is AccountDest.Phone,
            is AccountDest.Email,
            is AccountDest.OperatePassword,
            -> AccountDest.Security

            is AccountDest.Recharge,
            is AccountDest.Withdraw,
            is AccountDest.CreditRecords,
            -> AccountDest.Balance

            is AccountDest.RechargePay -> AccountDest.Recharge
            else -> AccountDest.Home
        }
    }

    when (val current = dest) {
        AccountDest.Home -> AccountScreen(
            onOpenProfile = { dest = AccountDest.Profile },
            onOpenSecurity = { dest = AccountDest.Security },
            onOpenBalance = { dest = AccountDest.Balance },
            onOpenTransactions = { dest = AccountDest.Transactions },
            onOpenTrafficWarning = { dest = AccountDest.TrafficWarning },
            onOpenApiKeys = { dest = AccountDest.ApiKeys },
            onOpenSshKeys = { dest = AccountDest.SshKeys },
            onOpenLogs = { dest = AccountDest.Logs },
            onOpenFiles = { dest = AccountDest.Files },
            onOpenHelp = { dest = AccountDest.Content(ContentEntry.HELP) },
            onOpenAnnouncements = { dest = AccountDest.Content(ContentEntry.ANNOUNCEMENTS) },
            onOpenNews = { dest = AccountDest.Content(ContentEntry.NEWS) },
            onOpenFeedback = { dest = AccountDest.Feedback },
            onOpenConsult = { dest = AccountDest.Consult },
        )

        AccountDest.Profile -> ProfileEditScreen(onBack = { dest = AccountDest.Home })

        AccountDest.Security -> SecurityScreen(
            onBack = { dest = AccountDest.Home },
            onOpenPassword = { dest = AccountDest.Password },
            onOpenPhone = { dest = AccountDest.Phone },
            onOpenEmail = { dest = AccountDest.Email },
            onOpenOperatePassword = { dest = AccountDest.OperatePassword },
        )

        AccountDest.Password -> PasswordChangeScreen(onBack = { dest = AccountDest.Security })
        AccountDest.Phone -> PhoneChangeScreen(onBack = { dest = AccountDest.Security })
        AccountDest.Email -> EmailChangeScreen(onBack = { dest = AccountDest.Security })
        AccountDest.OperatePassword -> OperatePasswordScreen(onBack = { dest = AccountDest.Security })

        AccountDest.Balance -> BalanceScreen(
            onBack = { dest = AccountDest.Home },
            onRecharge = { dest = AccountDest.Recharge },
            onWithdraw = { dest = AccountDest.Withdraw },
            onCreditRecords = { dest = AccountDest.CreditRecords },
        )

        AccountDest.Withdraw -> WithdrawScreen(onBack = { dest = AccountDest.Balance })

        AccountDest.Recharge -> RechargeScreen(
            onBack = { dest = AccountDest.Balance },
            onCreated = { dest = AccountDest.RechargePay(it) },
        )

        is AccountDest.RechargePay -> PayScreen(
            orderId = current.orderId,
            onBack = { dest = AccountDest.Recharge },
            onPaid = { dest = AccountDest.Balance },
            successMessage = "充值成功，金额将自动到账。",
        )

        AccountDest.CreditRecords -> CreditRecordsScreen(onBack = { dest = AccountDest.Balance })
        AccountDest.TrafficWarning -> TrafficWarningScreen(onBack = { dest = AccountDest.Home })
        AccountDest.ApiKeys -> ApiKeysScreen(onBack = { dest = AccountDest.Home })
        AccountDest.SshKeys -> SshKeysScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Transactions -> TransactionsScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Logs -> LogsScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Files -> FileDownloadScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Feedback -> FeedbackScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Consult -> ConsultScreen(onBack = { dest = AccountDest.Home })

        is AccountDest.Content -> ContentFlow(
            initial = current.entry,
            onExit = { dest = AccountDest.Home },
        )
    }
}
