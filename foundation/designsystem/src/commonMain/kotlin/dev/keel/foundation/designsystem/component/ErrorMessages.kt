package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.AppError
import dev.keel.foundation.common.Texts

/** What the person is told for each shared error, in their language. */
fun AppError.defaultMessage(): String = when (this) {
    AppError.Network -> Texts.Common.Errors.network
    AppError.InvalidCredentials -> Texts.Common.Errors.invalidCredentials
    AppError.EmailAlreadyInUse -> Texts.Common.Errors.emailInUse
    AppError.AccountExistsWithDifferentMethod -> Texts.Common.Errors.accountExistsWithPassword
    is AppError.RecentLoginRequired -> Texts.Common.Errors.recentLoginRequired
    AppError.WrongAccount -> Texts.Common.Errors.wrongAccount
    is AppError.Unknown -> Texts.Common.Errors.unknown
}
