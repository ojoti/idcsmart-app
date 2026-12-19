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
    data object Appearance : AccountDest
    data object Password : AccountDest
    data object Phone : AccountDest
    data object Email : AccountDest
    data object OperatePassword : AccountDest
    data object Balance : AccountDest
    data object Withdraw : AccountDest
    data object Recharge : AccountDest
    data class RechargePay(val orderId: Long) : AccountDest
    data object CardRecharge : AccountDest
    data object CreditRecords : AccountDest
    data object TrafficWarning : AccountDest
    data object ApiKeys : AccountDest
    data object SshKeys : AccountDest
    data object Transactions : AccountDest
    data object Logs : AccountDest
    data object Files : AccountDest
    data object Feedback : AccountDest
    data object Consult : AccountDest
    data object Certification : AccountDest
    data class CertificationForm(val type: String) : AccountDest
    data class CertificationPay(val orderId: Long, val type: String) : AccountDest
    data object SubAccounts : AccountDest
    data class SubAccountForm(val id: Long? = null) : AccountDest
    data class Content(val entry: ContentEntry) : AccountDest
}

@Composable
fun AccountTab() {
    var dest by remember { mutableStateOf<AccountDest>(AccountDest.Home) }

    BackHandler(enabled = dest != AccountDest.Home) {
        val current = dest
        dest = when (current) {
            is AccountDest.Password,
            is AccountDest.Phone,
            is AccountDest.Email,
            is AccountDest.OperatePassword,
            -> AccountDest.Security

            is AccountDest.Recharge,
            is AccountDest.Withdraw,
            is AccountDest.CreditRecords,
            -> AccountDest.Balance

            is AccountDest.RechargePay,
            is AccountDest.CardRecharge,
            -> AccountDest.Recharge
            is AccountDest.CertificationForm -> AccountDest.Certification
            is AccountDest.CertificationPay -> AccountDest.CertificationForm(current.type)
            is AccountDest.SubAccountForm -> AccountDest.SubAccounts
            else -> AccountDest.Home
        }
    }

    when (val current = dest) {
        AccountDest.Home -> AccountScreen(
            onOpenProfile = { dest = AccountDest.Profile },
            onOpenSecurity = { dest = AccountDest.Security },
            onOpenAppearance = { dest = AccountDest.Appearance },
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
            onOpenCertification = { dest = AccountDest.Certification },
            onOpenSubAccounts = { dest = AccountDest.SubAccounts },
        )

        AccountDest.Profile -> ProfileEditScreen(onBack = { dest = AccountDest.Home })

        AccountDest.Security -> SecurityScreen(
            onBack = { dest = AccountDest.Home },
            onOpenPassword = { dest = AccountDest.Password },
            onOpenPhone = { dest = AccountDest.Phone },
            onOpenEmail = { dest = AccountDest.Email },
            onOpenOperatePassword = { dest = AccountDest.OperatePassword },
        )

        AccountDest.Appearance -> AppearanceScreen(onBack = { dest = AccountDest.Home })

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
            onOpenCardRecharge = { dest = AccountDest.CardRecharge },
        )

        is AccountDest.RechargePay -> PayScreen(
            orderId = current.orderId,
            onBack = { dest = AccountDest.Recharge },
            onPaid = { dest = AccountDest.Balance },
            successMessage = "充值成功，金额将自动到账。",
        )

        AccountDest.CardRecharge -> CardRechargeScreen(onBack = { dest = AccountDest.Recharge })

        AccountDest.CreditRecords -> CreditRecordsScreen(onBack = { dest = AccountDest.Balance })
        AccountDest.TrafficWarning -> TrafficWarningScreen(onBack = { dest = AccountDest.Home })
        AccountDest.ApiKeys -> ApiKeysScreen(onBack = { dest = AccountDest.Home })
        AccountDest.SshKeys -> SshKeysScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Transactions -> TransactionsScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Logs -> LogsScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Files -> FileDownloadScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Feedback -> FeedbackScreen(onBack = { dest = AccountDest.Home })
        AccountDest.Consult -> ConsultScreen(onBack = { dest = AccountDest.Home })

        AccountDest.Certification -> CertificationScreen(
            onBack = { dest = AccountDest.Home },
            onStartForm = { dest = AccountDest.CertificationForm(it) },
        )

        is AccountDest.CertificationForm -> CertificationFormScreen(
            type = current.type,
            onBack = { dest = AccountDest.Certification },
            onSubmitted = { dest = AccountDest.Certification },
            onGoPay = { dest = AccountDest.CertificationPay(it, current.type) },
        )

        is AccountDest.CertificationPay -> PayScreen(
            orderId = current.orderId,
            onBack = { dest = AccountDest.CertificationForm(current.type) },
            onPaid = { dest = AccountDest.CertificationForm(current.type) },
            successMessage = "支付成功，请填写并提交实名认证资料。",
        )

        AccountDest.SubAccounts -> SubAccountsScreen(
            onBack = { dest = AccountDest.Home },
            onCreate = { dest = AccountDest.SubAccountForm(null) },
            onEdit = { dest = AccountDest.SubAccountForm(it) },
        )

        is AccountDest.SubAccountForm -> SubAccountFormScreen(
            accountId = current.id,
            onBack = { dest = AccountDest.SubAccounts },
            onSaved = { dest = AccountDest.SubAccounts },
        )

        is AccountDest.Content -> ContentFlow(
            initial = current.entry,
            onExit = { dest = AccountDest.Home },
        )
    }
}
