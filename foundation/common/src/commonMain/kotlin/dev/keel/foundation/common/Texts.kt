// Generated from config/texts (python3 -I tools/texts.py): do not edit by hand.
@file:Suppress("all")

package dev.keel.foundation.common

/**
 * The app's texts, in the person's language ([AppLanguage]). Each section is a file in `config/texts`;
 * the comment on each text is what it says in English, so you can find it.
 */
object Texts {
    /** The languages the app has. The first one is the fallback: what another one is missing comes out in it. */
    val languages: List<String> = listOf("en", "es")
    /** What each one is called, said in that language (common.languageName), in the same order. */
    val languageNames: List<String> = listOf("English", "Español")
    private val l: Int get() = AppLanguage.index(languages)

    object Access {
        /** Getting your account ready */
        val preparing: String get() = when (l) { 1 -> "Preparando tu cuenta"; else -> "Getting your account ready" }
        /** We couldn't confirm your access. Check your connection. */
        val offline: String get() = when (l) { 1 -> "No pudimos confirmar tu acceso. Revisa tu conexión."; else -> "We couldn't confirm your access. Check your connection." }
        /** Back */
        val stepBack: String get() = when (l) { 1 -> "Atrás"; else -> "Back" }
        /** Skip */
        val skip: String get() = when (l) { 1 -> "Saltar"; else -> "Skip" }
        /** Not now */
        val notNow: String get() = when (l) { 1 -> "Ahora no"; else -> "Not now" }
        object Welcome {
            /** WELCOME */
            val eyebrow: String get() = when (l) { 1 -> "BIENVENIDA"; else -> "WELCOME" }
            /** Hi, {name}. Great to see you on {app}. */
            fun hello(name: Any, app: Any): String = when (l) { 1 -> "Hola, ${name}. Qué gusto verte en ${app}."; else -> "Hi, ${name}. Great to see you on ${app}." }
            /** Great to see you on {app}. */
            fun helloNoName(app: Any): String = when (l) { 1 -> "Qué gusto verte en ${app}."; else -> "Great to see you on ${app}." }
            /** Let's set up the app the way you like it. It only takes a few steps, and you can change everything later in Profile. */
            val detail: String get() = when (l) { 1 -> "Vamos a dejar la app a tu gusto. Son unos pasos y todo lo puedes cambiar después en Perfil."; else -> "Let's set up the app the way you like it. It only takes a few steps, and you can change everything later in Profile." }
            /** Get started */
            val start: String get() = when (l) { 1 -> "Empezar"; else -> "Get started" }
        }

        object Privacy {
            /** Your privacy */
            val eyebrow: String get() = when (l) { 1 -> "Tu privacidad"; else -> "Your privacy" }
            /** Your privacy comes first */
            val title: String get() = when (l) { 1 -> "Tu privacidad, primero"; else -> "Your privacy comes first" }
            /** Before you come in, here is what we do with your data. */
            val detail: String get() = when (l) { 1 -> "Antes de entrar, esto es lo que hacemos con tus datos."; else -> "Before you come in, here is what we do with your data." }
            /** Accept and continue */
            val accept: String get() = when (l) { 1 -> "Aceptar y continuar"; else -> "Accept and continue" }
            /** I don't accept, sign out */
            val decline: String get() = when (l) { 1 -> "No acepto, cerrar sesión"; else -> "I don't accept, sign out" }
            /** Also */
            val also: String get() = when (l) { 1 -> "Además"; else -> "Also" }
            /** Read the full privacy notice */
            val readFull: String get() = when (l) { 1 -> "Leer el aviso de privacidad completo"; else -> "Read the full privacy notice" }
            /** Hide the full notice */
            val hideFull: String get() = when (l) { 1 -> "Ocultar el aviso completo"; else -> "Hide the full notice" }
            /** I have read and accept the privacy notice. */
            val agree: String get() = when (l) { 1 -> "Leí y acepto el aviso de privacidad."; else -> "I have read and accept the privacy notice." }
            /** Couldn't save. Check your connection. */
            val saveFailed: String get() = when (l) { 1 -> "No se pudo guardar. Revisa tu conexión."; else -> "Couldn't save. Check your connection." }
            /** We store your name and email for your account. */
            val summaryAccount: String get() = when (l) { 1 -> "Guardamos tu nombre y correo para tu cuenta."; else -> "We store your name and email for your account." }
            /** We store the branch and groups you choose, to show you their information and notices. */
            val summaryPlaces: String get() = when (l) { 1 -> "Guardamos la sucursal y los grupos que elijas, para mostrarte su información y sus avisos."; else -> "We store the branch and groups you choose, to show you their information and notices." }
            /** Whoever operates the app can see accounts (name, branches and groups) to look after it: handling problems, suspending an account that harms others and, if necessary, deleting it. */
            val summaryOperator: String get() = when (l) { 1 -> "Quien opera la app ve las cuentas (nombre, sucursales y grupos) para cuidarla: atender problemas, suspender una cuenta que dañe a los demás y, si hace falta, borrarla."; else -> "Whoever operates the app can see accounts (name, branches and groups) to look after it: handling problems, suspending an account that harms others and, if necessary, deleting it." }
            /** We keep a record of what you open in the app and for how long. Only you can see it. */
            val summaryActivity: String get() = when (l) { 1 -> "Llevamos la cuenta de lo que abres en la app y cuánto tiempo. Solo tú la ves."; else -> "We keep a record of what you open in the app and for how long. Only you can see it." }
            /** If you have a branch or group, your phone subscribes to its notices so you receive them. You can turn them off in your phone's notification settings. */
            val summaryAnnouncements: String get() = when (l) { 1 -> "Si tienes sucursal o grupo, tu teléfono se suscribe a sus avisos para que te lleguen. Los apagas en los ajustes de notificaciones del teléfono."; else -> "If you have a branch or group, your phone subscribes to its notices so you receive them. You can turn them off in your phone's notification settings." }
            /** We measure which screens are used and whether the app crashes, without your name or email, to improve it. */
            val summaryAnalytics: String get() = when (l) { 1 -> "Medimos qué pantallas se usan y si la app falla, sin tu nombre ni correo, para mejorarla."; else -> "We measure which screens are used and whether the app crashes, without your name or email, to improve it." }
            /** If you request a role, whoever can give it and whoever operates the app see your name and your note. */
            val summaryRequests: String get() = when (l) { 1 -> "Si solicitas una función, quien puede darla y quien opera la app ven tu nombre y tu nota."; else -> "If you request a role, whoever can give it and whoever operates the app see your name and your note." }
            /** We don't sell your data or share it with other companies, except what's needed to run the app. */
            val summaryNoSale: String get() = when (l) { 1 -> "No vendemos tus datos ni los compartimos con otras empresas, salvo lo necesario para que la app funcione."; else -> "We don't sell your data or share it with other companies, except what's needed to run the app." }
            /** You can delete your account and all your data from your profile at any time. */
            val summaryDelete: String get() = when (l) { 1 -> "Puedes borrar tu cuenta y todos tus datos desde tu perfil cuando quieras."; else -> "You can delete your account and all your data from your profile at any time." }
        }

        object Notice {
            /** Data controller. {owner}, located at {address}, is responsible for processing your personal data. */
            fun responsible(owner: Any, address: Any): String = when (l) { 1 -> "Responsable. ${owner}, con domicilio en ${address}, es responsable del tratamiento de tus datos personales."; else -> "Data controller. ${owner}, located at ${address}, is responsible for processing your personal data." }
            /** Data we process. Identification: name and email address (from your account, or from your Google or Apple account if you sign in with them; with Apple you can hide your email). App usage: the branch and groups you choose, what you save, your activity diary (what you opened, how many times and for how long, per day), which only you can see, and the roles you are assigned; if you request a role, which one, where and your note, which, along with your name, whoever can give it and whoever operates the app can see; if you report content, what you reported, the reason and your note, which only whoever operates the app can see; if your account is suspended, the reason, who did it and when; usage statistics and crash reports without your name or email. */
            val data: String get() = when (l) { 1 -> "Datos que tratamos. Identificación: nombre y correo electrónico (de tu cuenta, o de tu cuenta de Google o de Apple si entras con ellas; con Apple puedes ocultar tu correo). De uso de la app: la sucursal y los grupos que eliges, lo que guardas, tu diario de actividad (qué abriste, cuántas veces y cuánto tiempo, por día), que solo tú ves, y las funciones que te asignen; si solicitas una función, cuál, dónde y tu nota, que junto con tu nombre ven quien puede darla y quien opera la app; si reportas un contenido, qué reportaste, el motivo y tu nota, que solo ve quien opera la app; si suspenden tu cuenta, el motivo, quién y cuándo; estadísticas de uso y reportes de fallas sin tu nombre ni correo."; else -> "Data we process. Identification: name and email address (from your account, or from your Google or Apple account if you sign in with them; with Apple you can hide your email). App usage: the branch and groups you choose, what you save, your activity diary (what you opened, how many times and for how long, per day), which only you can see, and the roles you are assigned; if you request a role, which one, where and your note, which, along with your name, whoever can give it and whoever operates the app can see; if you report content, what you reported, the reason and your note, which only whoever operates the app can see; if your account is suspended, the reason, who did it and when; usage statistics and crash reports without your name or email." }
            /** Purposes. To give you access to the app; to show you your branch's information; to send you notices from your branch, from your groups and general ones; to improve the app with usage statistics; so that whoever operates the app can look after it and handle what you report. We don't use your data for advertising and we don't sell it. */
            val purposes: String get() = when (l) { 1 -> "Finalidades. Darte acceso a la app; mostrarte la información de tu sucursal; enviarte los avisos de tu sucursal, de tus grupos y generales; mejorar la app con las estadísticas de uso; que quien opera la app pueda cuidarla y atender lo que reportes. No usamos tus datos para publicidad ni los vendemos."; else -> "Purposes. To give you access to the app; to show you your branch's information; to send you notices from your branch, from your groups and general ones; to improve the app with usage statistics; so that whoever operates the app can look after it and handle what you report. We don't use your data for advertising and we don't sell it." }
            /** Where it is stored. In Google Firebase services (authentication, database, messaging for notices, analytics and crash reports), which may be located outside your country, with rules that only let you see and change your own data. A copy is kept encrypted on your phone. */
            val storage: String get() = when (l) { 1 -> "Dónde se guardan. En servicios de Google Firebase (autenticación, base de datos, mensajería para los avisos, analítica y reportes de fallas), que pueden estar fuera de tu país, con reglas que solo te dejan ver y cambiar tus propios datos. Una copia queda cifrada en tu teléfono."; else -> "Where it is stored. In Google Firebase services (authentication, database, messaging for notices, analytics and crash reports), which may be located outside your country, with rules that only let you see and change your own data. A copy is kept encrypted on your phone." }
            /** Transfers. We don't share your data with third parties, except as needed to operate those services or if an authority requires it in accordance with the law. */
            val transfers: String get() = when (l) { 1 -> "Transferencias. No compartimos tus datos con terceros, salvo lo necesario para operar esos servicios o si una autoridad lo requiere conforme a la ley."; else -> "Transfers. We don't share your data with third parties, except as needed to operate those services or if an authority requires it in accordance with the law." }
            /** Your rights. You can access your data, correct it, cancel it or object to its use, and withdraw your consent. Delete your account and all your data from Profile › Delete my account, or write to us at {contact}. */
            fun rights(contact: Any): String = when (l) { 1 -> "Tus derechos. Puedes acceder a tus datos, corregirlos, cancelarlos u oponerte a su uso, y retirar tu consentimiento. Borra tu cuenta y todos tus datos desde Perfil › Borrar mi cuenta, o escríbenos a ${contact}."; else -> "Your rights. You can access your data, correct it, cancel it or object to its use, and withdraw your consent. Delete your account and all your data from Profile › Delete my account, or write to us at ${contact}." }
            /** Changes. If this notice changes, we will show it to you again so you can accept it. */
            val changes: String get() = when (l) { 1 -> "Cambios. Si este aviso cambia, te lo mostraremos de nuevo para que lo aceptes."; else -> "Changes. If this notice changes, we will show it to you again so you can accept it." }
            /** The full policy is at {url}. */
            fun fullPolicy(url: Any): String = when (l) { 1 -> "La política completa está en ${url}."; else -> "The full policy is at ${url}." }
        }

        object Code {
            /** Beta access */
            val title: String get() = when (l) { 1 -> "Acceso a la prueba"; else -> "Beta access" }
            /** {app} is in closed beta. To get in, enter the access code that was shared with you. It works only once. */
            fun detail(app: Any): String = when (l) { 1 -> "${app} está en prueba cerrada. Para entrar escribe el código de acceso que te compartieron. Sirve una sola vez."; else -> "${app} is in closed beta. To get in, enter the access code that was shared with you. It works only once." }
            /** Access code */
            val label: String get() = when (l) { 1 -> "Código de acceso"; else -> "Access code" }
            /** Enter */
            val enter: String get() = when (l) { 1 -> "Entrar"; else -> "Enter" }
            /** No connection. Try again. */
            val network: String get() = when (l) { 1 -> "Sin conexión. Intenta de nuevo."; else -> "No connection. Try again." }
            /** Something went wrong. Try again. */
            val failed: String get() = when (l) { 1 -> "Algo falló. Intenta de nuevo."; else -> "Something went wrong. Try again." }
        }

        object Verify {
            /** Confirm your email */
            val title: String get() = when (l) { 1 -> "Confirma tu correo"; else -> "Confirm your email" }
            /** We sent a link to {email}. Open it and come back here. */
            fun sentTo(email: Any): String = when (l) { 1 -> "Te mandamos un enlace a ${email}. Ábrelo y vuelve aquí."; else -> "We sent a link to ${email}. Open it and come back here." }
            /** We sent a link to your email. Open it and come back here. */
            val sentToYours: String get() = when (l) { 1 -> "Te mandamos un enlace a tu correo. Ábrelo y vuelve aquí."; else -> "We sent a link to your email. Open it and come back here." }
            /** I've confirmed it */
            val confirmed: String get() = when (l) { 1 -> "Ya lo confirmé"; else -> "I've confirmed it" }
            /** Use another account */
            val otherAccount: String get() = when (l) { 1 -> "Usar otra cuenta"; else -> "Use another account" }
            /** If you don't see it in a few minutes, check your spam or promotions folder. */
            val checkSpam: String get() = when (l) { 1 -> "Si no lo ves en unos minutos, revisa tu carpeta de spam o de promociones."; else -> "If you don't see it in a few minutes, check your spam or promotions folder." }
            /** Send me the email again */
            val resend: String get() = when (l) { 1 -> "Mandarme el correo otra vez"; else -> "Send me the email again" }
            /** You can ask for another in {seconds} s */
            fun resendWait(seconds: Any): String = when (l) { 1 -> "Puedes pedir otro en ${seconds} s"; else -> "You can ask for another in ${seconds} s" }
            /** Done, we sent it again. */
            val resent: String get() = when (l) { 1 -> "Listo, te lo mandamos otra vez."; else -> "Done, we sent it again." }
            /** Couldn't send it. Wait a few minutes and try again. */
            val resendFailed: String get() = when (l) { 1 -> "No se pudo mandar. Espera unos minutos y vuelve a intentarlo."; else -> "Couldn't send it. Wait a few minutes and try again." }
            /** It doesn't show as confirmed yet. Open the link in the email and try again. */
            val notYet: String get() = when (l) { 1 -> "Todavía no aparece confirmado. Abre el enlace del correo y vuelve a intentarlo."; else -> "It doesn't show as confirmed yet. Open the link in the email and try again." }
            /** No connection. Check your internet and try again. */
            val network: String get() = when (l) { 1 -> "Sin conexión. Revisa tu internet y vuelve a intentarlo."; else -> "No connection. Check your internet and try again." }
            /** Something went wrong. Try again. */
            val failed: String get() = when (l) { 1 -> "Algo salió mal. Vuelve a intentarlo."; else -> "Something went wrong. Try again." }
            /** Confirm your email to post */
            val publishTitle: String get() = when (l) { 1 -> "Confirma tu correo para publicar"; else -> "Confirm your email to post" }
            /** You can read everything on {app}. To post something others can see, open the link we sent to {email}. If you don't see it, check spam or promotions. */
            fun publishDetail(app: Any, email: Any): String = when (l) { 1 -> "Puedes leer todo en ${app}. Para publicar algo que ven otros, abre el enlace que te mandamos a ${email}. Si no lo ves, revisa spam o promociones."; else -> "You can read everything on ${app}. To post something others can see, open the link we sent to ${email}. If you don't see it, check spam or promotions." }
            /** You can read everything on {app}. To post something others can see, open the link we sent to your email. If you don't see it, check spam or promotions. */
            fun publishDetailYours(app: Any): String = when (l) { 1 -> "Puedes leer todo en ${app}. Para publicar algo que ven otros, abre el enlace que te mandamos a tu correo. Si no lo ves, revisa spam o promociones."; else -> "You can read everything on ${app}. To post something others can see, open the link we sent to your email. If you don't see it, check spam or promotions." }
        }

        object Summary {
            /** All set */
            val eyebrow: String get() = when (l) { 1 -> "Todo listo"; else -> "All set" }
            /** Welcome, {name} */
            fun welcome(name: Any): String = when (l) { 1 -> "Te damos la bienvenida, ${name}"; else -> "Welcome, ${name}" }
            /** Welcome */
            val welcomeNoName: String get() = when (l) { 1 -> "Te damos la bienvenida"; else -> "Welcome" }
            /** Go to {app} */
            fun enter(app: Any): String = when (l) { 1 -> "Entrar a ${app}"; else -> "Go to ${app}" }
            /** Here's your setup */
            val title: String get() = when (l) { 1 -> "Así quedó"; else -> "Here's your setup" }
            /** You can change all of this in your profile. */
            val changeLater: String get() = when (l) { 1 -> "Todo esto lo cambias en tu perfil."; else -> "You can change all of this in your profile." }
        }
    }

    object Auth {
        /** Continue with Google */
        val continueWithGoogle: String get() = when (l) { 1 -> "Continuar con Google"; else -> "Continue with Google" }
        /** Continue with Apple */
        val continueWithApple: String get() = when (l) { 1 -> "Continuar con Apple"; else -> "Continue with Apple" }
        /** privacy notice */
        val privacyNotice: String get() = when (l) { 1 -> "aviso de privacidad"; else -> "privacy notice" }
        /** Appearance */
        val appearance: String get() = when (l) { 1 -> "Apariencia"; else -> "Appearance" }
        object Browser {
            /** All set. You can go back to {app} now. */
            fun done(app: Any): String = when (l) { 1 -> "Listo. Ya puedes volver a ${app}."; else -> "All set. You can go back to ${app} now." }
            /** Sign-in wasn't completed. Go back to {app} and try again. */
            fun failed(app: Any): String = when (l) { 1 -> "No se completó el inicio de sesión. Vuelve a ${app} e intenta de nuevo."; else -> "Sign-in wasn't completed. Go back to ${app} and try again." }
        }
    }

    object Branches {
        /** Your branch */
        val yours: String get() = when (l) { 1 -> "Tu sucursal"; else -> "Your branch" }
        /** Which branch do you go to? */
        val title: String get() = when (l) { 1 -> "¿A qué sucursal vas?"; else -> "Which branch do you go to?" }
        /** You'll see its information and get its notices. Change it anytime in your profile. */
        val detail: String get() = when (l) { 1 -> "Verás su información y recibirás sus avisos. La cambias cuando quieras en tu perfil."; else -> "You'll see its information and get its notices. Change it anytime in your profile." }
        /** Not chosen */
        val notChosen: String get() = when (l) { 1 -> "Sin elegir"; else -> "Not chosen" }
        /** Yours now: {branch} */
        fun current(branch: Any): String = when (l) { 1 -> "La tuya ahora: ${branch}"; else -> "Yours now: ${branch}" }
        /** There are more. Search by name or place. */
        val more: String get() = when (l) { 1 -> "Hay más. Busca por nombre o lugar."; else -> "There are more. Search by name or place." }
        /** There are no branches yet. */
        val none: String get() = when (l) { 1 -> "Todavía no hay sucursales."; else -> "There are no branches yet." }
        /** Couldn't save your branch. Check your connection and try again. */
        val saveFailed: String get() = when (l) { 1 -> "No se pudo guardar tu sucursal. Revisa tu conexión e intenta de nuevo."; else -> "Couldn't save your branch. Check your connection and try again." }
    }

    object Brand {
        /** Everything for your project, in one place. */
        val tagline: String get() = when (l) { 1 -> "Todo lo de tu proyecto, en un solo lugar."; else -> "Everything for your project, in one place." }
    }

    object Codes {
        /** The code has {length} letters and numbers. */
        fun length(length: Any): String = when (l) { 1 -> "El código tiene ${length} letras y números."; else -> "The code has ${length} letters and numbers." }
        /** We couldn't find that code. Check that you typed it correctly. */
        val notFound: String get() = when (l) { 1 -> "No encontramos ese código. Revisa que esté bien escrito."; else -> "We couldn't find that code. Check that you typed it correctly." }
        /** That code is not for getting into the app. */
        val notForAccess: String get() = when (l) { 1 -> "Ese código no es de acceso a la app."; else -> "That code is not for getting into the app." }
        /** That code has already been used. Ask for a new one. */
        val used: String get() = when (l) { 1 -> "Ese código ya se usó. Pide uno nuevo."; else -> "That code has already been used. Ask for a new one." }
        /** That code has expired. Ask for a new one. */
        val expired: String get() = when (l) { 1 -> "Ese código ya venció. Pide uno nuevo."; else -> "That code has expired. Ask for a new one." }
        /** We couldn't use the code ({status}). */
        fun failedStatus(status: Any): String = when (l) { 1 -> "No se pudo usar el código (${status})."; else -> "We couldn't use the code (${status})." }
    }

    object Common {
        /** Back */
        val back: String get() = when (l) { 1 -> "Volver"; else -> "Back" }
        /** Close */
        val close: String get() = when (l) { 1 -> "Cerrar"; else -> "Close" }
        /** Cancel */
        val cancel: String get() = when (l) { 1 -> "Cancelar"; else -> "Cancel" }
        /** Save */
        val save: String get() = when (l) { 1 -> "Guardar"; else -> "Save" }
        /** Continue */
        val next: String get() = when (l) { 1 -> "Continuar"; else -> "Continue" }
        /** Try again */
        val retry: String get() = when (l) { 1 -> "Reintentar"; else -> "Try again" }
        /** Done */
        val done: String get() = when (l) { 1 -> "Listo"; else -> "Done" }
        /** See all */
        val seeAll: String get() = when (l) { 1 -> "Ver todo"; else -> "See all" }
        /** See more */
        val seeMore: String get() = when (l) { 1 -> "Ver más"; else -> "See more" }
        /** Sign in */
        val signIn: String get() = when (l) { 1 -> "Inicia sesión"; else -> "Sign in" }
        /** Sign out */
        val signOut: String get() = when (l) { 1 -> "Cerrar sesión"; else -> "Sign out" }
        /** English */
        val languageName: String get() = when (l) { 1 -> "Español"; else -> "English" }
        /** Email */
        val email: String get() = when (l) { 1 -> "Correo"; else -> "Email" }
        /** Password */
        val password: String get() = when (l) { 1 -> "Contraseña"; else -> "Password" }
        /** Profile */
        val profile: String get() = when (l) { 1 -> "Perfil"; else -> "Profile" }
        /** Your profile */
        val yourProfile: String get() = when (l) { 1 -> "Tu perfil"; else -> "Your profile" }
        /** Saved */
        val saved: String get() = when (l) { 1 -> "Guardados"; else -> "Saved" }
        /** What's new */
        val whatsNew: String get() = when (l) { 1 -> "Lo nuevo"; else -> "What's new" }
        /** You */
        val you: String get() = when (l) { 1 -> "Tú"; else -> "You" }
        /** Coming soon */
        val soon: String get() = when (l) { 1 -> "Pronto"; else -> "Coming soon" }
        /** No name */
        val noName: String get() = when (l) { 1 -> "Sin nombre"; else -> "No name" }
        object Errors {
            /** No connection. Check your internet and try again. */
            val network: String get() = when (l) { 1 -> "Sin conexión. Revisa tu internet e intenta de nuevo."; else -> "No connection. Check your internet and try again." }
            /** Wrong email or password. */
            val invalidCredentials: String get() = when (l) { 1 -> "Correo o contraseña incorrectos."; else -> "Wrong email or password." }
            /** There is already an account with that email. */
            val emailInUse: String get() = when (l) { 1 -> "Ya existe una cuenta con ese correo."; else -> "There is already an account with that email." }
            /** That email already has an account. Sign in with your password. */
            val accountExistsWithPassword: String get() = when (l) { 1 -> "Ese correo ya tiene cuenta. Entra con tu contraseña."; else -> "That email already has an account. Sign in with your password." }
            /** For your security, sign in again to continue. */
            val recentLoginRequired: String get() = when (l) { 1 -> "Por seguridad, vuelve a entrar para continuar."; else -> "For your security, sign in again to continue." }
            /** That is not the account you signed in with. */
            val wrongAccount: String get() = when (l) { 1 -> "Esa no es la cuenta con la que entraste."; else -> "That is not the account you signed in with." }
            /** Something went wrong. Try again. */
            val unknown: String get() = when (l) { 1 -> "Algo salió mal. Intenta de nuevo."; else -> "Something went wrong. Try again." }
            /** This needs the server, and the app is not connected to one. */
            val noServer: String get() = when (l) { 1 -> "Esto necesita el servidor, y la app no está conectada a uno."; else -> "This needs the server, and the app is not connected to one." }
            /** Sign in to continue. */
            val signInFirst: String get() = when (l) { 1 -> "Inicia sesión para continuar."; else -> "Sign in to continue." }
            /** Enter a valid email */
            val invalidEmail: String get() = when (l) { 1 -> "Ingresa un correo válido"; else -> "Enter a valid email" }
            /** Add a Google account to your phone to continue. */
            val noGoogleAccount: String get() = when (l) { 1 -> "Agrega una cuenta de Google en tu teléfono para continuar."; else -> "Add a Google account to your phone to continue." }
        }
    }

    object Content {
        /** Content */
        val initializer: String get() = when (l) { 1 -> "Contenido"; else -> "Content" }
        /** This isn't available for your account. */
        val closed: String get() = when (l) { 1 -> "Esto no está disponible para tu cuenta."; else -> "This isn't available for your account." }
        /** Your sections */
        val closedInitializer: String get() = when (l) { 1 -> "Tus secciones"; else -> "Your sections" }
    }

    object Dashboard {
        /** Couldn't open the link */
        val linkFailed: String get() = when (l) { 1 -> "No se pudo abrir el enlace"; else -> "Couldn't open the link" }
        /** This section isn't in the app yet */
        val sectionNotInApp: String get() = when (l) { 1 -> "Esta sección todavía no está en la app"; else -> "This section isn't in the app yet" }
        /** This isn't in the app yet. Coming soon. */
        val notInAppYet: String get() = when (l) { 1 -> "Esto todavía no está en la app. Pronto."; else -> "This isn't in the app yet. Coming soon." }
        /** We couldn't find “{query}”. Try another word or use Search. */
        fun filterEmpty(query: Any): String = when (l) { 1 -> "No encontramos «${query}». Prueba con otra palabra o usa Buscar."; else -> "We couldn't find “${query}”. Try another word or use Search." }
        /** View original › */
        val viewOriginal: String get() = when (l) { 1 -> "Ver original ›"; else -> "View original ›" }
        /** We couldn't load this section. Check your connection and try again. */
        val loadFailed: String get() = when (l) { 1 -> "No pudimos cargar esta sección. Revisa tu conexión e intenta de nuevo."; else -> "We couldn't load this section. Check your connection and try again." }
        /** What would you like today? */
        val searchHint: String get() = when (l) { 1 -> "¿Qué quieres hoy?"; else -> "What would you like today?" }
        /** See the next one */
        val nextHero: String get() = when (l) { 1 -> "Ver la siguiente"; else -> "See the next one" }
        /** Sections */
        val initializer: String get() = when (l) { 1 -> "Secciones"; else -> "Sections" }
    }

    object Demo {
        /** Sample organization */
        val organization: String get() = when (l) { 1 -> "Organización de ejemplo"; else -> "Sample organization" }
        /** Downtown branch */
        val branchCenter: String get() = when (l) { 1 -> "Sucursal Centro"; else -> "Downtown branch" }
        /** North branch */
        val branchNorth: String get() = when (l) { 1 -> "Sucursal Norte"; else -> "North branch" }
        /** Morning shift */
        val group: String get() = when (l) { 1 -> "Turno de la mañana"; else -> "Morning shift" }
        /** Sample person */
        val person: String get() = when (l) { 1 -> "Persona de ejemplo"; else -> "Sample person" }
        /** Another person */
        val otherPerson: String get() = when (l) { 1 -> "Otra persona"; else -> "Another person" }
        /** Someone new */
        val applicant: String get() = when (l) { 1 -> "Alguien nuevo"; else -> "Someone new" }
        /** I start on Monday */
        val requestNote: String get() = when (l) { 1 -> "Empiezo el lunes"; else -> "I start on Monday" }
        /** Sample customer */
        val customer: String get() = when (l) { 1 -> "Cliente de ejemplo"; else -> "Sample customer" }
    }

    object Design {
        /** Search */
        val search: String get() = when (l) { 1 -> "Buscar"; else -> "Search" }
        /** Search the app */
        val searchInApp: String get() = when (l) { 1 -> "Busca en la app"; else -> "Search the app" }
        /** Clear */
        val clear: String get() = when (l) { 1 -> "Borrar"; else -> "Clear" }
        /** Loading */
        val loading: String get() = when (l) { 1 -> "Cargando"; else -> "Loading" }
        /** Open */
        val open: String get() = when (l) { 1 -> "Abrir"; else -> "Open" }
        /** Share */
        val share: String get() = when (l) { 1 -> "Compartir"; else -> "Share" }
        /** View */
        val view: String get() = when (l) { 1 -> "Ver"; else -> "View" }
        /** View › */
        val viewChevron: String get() = when (l) { 1 -> "Ver ›"; else -> "View ›" }
        /** Change */
        val change: String get() = when (l) { 1 -> "Cambiar"; else -> "Change" }
        /** Change address */
        val changeAddress: String get() = when (l) { 1 -> "Cambiar dirección"; else -> "Change address" }
        /** Back to top */
        val backToTop: String get() = when (l) { 1 -> "Volver arriba"; else -> "Back to top" }
        /** Go back to */
        val returnTo: String get() = when (l) { 1 -> "Volver a"; else -> "Go back to" }
        /** Got it */
        val gotIt: String get() = when (l) { 1 -> "Entendido"; else -> "Got it" }
        /** Next */
        val nextUp: String get() = when (l) { 1 -> "Siguiente"; else -> "Next" }
        /** Done */
        val completed: String get() = when (l) { 1 -> "Hecho"; else -> "Done" }
        /** Live */
        val live: String get() = when (l) { 1 -> "En vivo"; else -> "Live" }
        /** Watch now */
        val watchNow: String get() = when (l) { 1 -> "Ver ahora"; else -> "Watch now" }
        /** Remove from Saved */
        val removeFromSaved: String get() = when (l) { 1 -> "Quitar de Guardados"; else -> "Remove from Saved" }
        /** Show password */
        val showPassword: String get() = when (l) { 1 -> "Mostrar contraseña"; else -> "Show password" }
        /** Hide password */
        val hidePassword: String get() = when (l) { 1 -> "Ocultar contraseña"; else -> "Hide password" }
        /** Notices */
        val notices: String get() = when (l) { 1 -> "Avisos"; else -> "Notices" }
        /** Notices, {unread} unread */
        fun noticesUnread(unread: Any): String = when (l) { 1 -> "Avisos, ${unread} sin leer"; else -> "Notices, ${unread} unread" }
        /** There's something new */
        val somethingNew: String get() = when (l) { 1 -> "Hay algo nuevo"; else -> "There's something new" }
        /** Expanded */
        val expanded: String get() = when (l) { 1 -> "Abierto"; else -> "Expanded" }
        /** Collapsed */
        val collapsed: String get() = when (l) { 1 -> "Cerrado"; else -> "Collapsed" }
        /** {minutes} min */
        fun minutes(minutes: Any): String = when (l) { 1 -> "${minutes} min"; else -> "${minutes} min" }
        /** {done} of {total} */
        fun progress(done: Any, total: Any): String = when (l) { 1 -> "${done} de ${total}"; else -> "${done} of ${total}" }
        /** Call {name} */
        fun call(name: Any): String = when (l) { 1 -> "Llamar a ${name}"; else -> "Call ${name}" }
        /** Email {name} */
        fun writeTo(name: Any): String = when (l) { 1 -> "Escribir a ${name}"; else -> "Email ${name}" }
        /** Read {reference} */
        fun read(reference: Any): String = when (l) { 1 -> "Leer ${reference}"; else -> "Read ${reference}" }
        /** Unavailable */
        val unavailable: String get() = when (l) { 1 -> "No disponible"; else -> "Unavailable" }
        /** {section} isn't available right now */
        fun unavailableTitle(section: Any): String = when (l) { 1 -> "${section} no está disponible por ahora"; else -> "${section} isn't available right now" }
        /** {version} · test server */
        fun versionOnTestServer(version: Any): String = when (l) { 1 -> "${version} · servidor de prueba"; else -> "${version} · test server" }
        /** {count} seconds */
        fun seconds(count: Int): String = when (l) { 1 -> "${count} segundos"; else -> if (count == 1) "${count} second" else "${count} seconds" }
        object Branches {
            /** Name or place */
            val placeholder: String get() = when (l) { 1 -> "Nombre o lugar"; else -> "Name or place" }
            /** All */
            val all: String get() = when (l) { 1 -> "Todas"; else -> "All" }
            /** No branches with that name. */
            val empty: String get() = when (l) { 1 -> "No hay sucursales con ese nombre."; else -> "No branches with that name." }
            /** No branches with that name. Try “All”. */
            val emptyTryAll: String get() = when (l) { 1 -> "No hay sucursales con ese nombre. Prueba con «Todas»."; else -> "No branches with that name. Try “All”." }
        }

        object Steps {
            /** Go to step {number} */
            fun goToStep(number: Any): String = when (l) { 1 -> "Ir al paso ${number}"; else -> "Go to step ${number}" }
            /** Go to {name} */
            fun goTo(name: Any): String = when (l) { 1 -> "Ir a ${name}"; else -> "Go to ${name}" }
            /** Completed */
            val finished: String get() = when (l) { 1 -> "Terminado"; else -> "Completed" }
            /** Step {step} of {total}, done */
            fun stateDone(step: Any, total: Any): String = when (l) { 1 -> "Paso ${step} de ${total}, hecho"; else -> "Step ${step} of ${total}, done" }
            /** Step {step} of {total}, current */
            fun stateCurrent(step: Any, total: Any): String = when (l) { 1 -> "Paso ${step} de ${total}, actual"; else -> "Step ${step} of ${total}, current" }
            /** Step {step} of {total}, not started */
            fun statePending(step: Any, total: Any): String = when (l) { 1 -> "Paso ${step} de ${total}, pendiente"; else -> "Step ${step} of ${total}, not started" }
        }

        object Reaction {
            /** Love it */
            val love: String get() = when (l) { 1 -> "Me encanta"; else -> "Love it" }
            /** You love it */
            val loved: String get() = when (l) { 1 -> "Te encanta"; else -> "You love it" }
            /** Saved to your account */
            val keptInAccount: String get() = when (l) { 1 -> "Quedó en tu cuenta"; else -> "Saved to your account" }
            /** Tap the seal if you liked it */
            val tapIfLiked: String get() = when (l) { 1 -> "Toca el sello si te gustó"; else -> "Tap the seal if you liked it" }
            /** You and {count} others */
            fun youAndOthers(count: Int): String = when (l) { 1 -> if (count == 1) "Tú y 1 persona más" else "Tú y ${count} personas más"; else -> if (count == 1) "You and 1 other person" else "You and ${count} others" }
            /** {count} people loved it */
            fun lovedBy(count: Int): String = when (l) { 1 -> "A ${count} personas les encantó"; else -> if (count == 1) "${count} person loved it" else "${count} people loved it" }
        }

        object Streak {
            /** New record! */
            val newRecord: String get() = when (l) { 1 -> "¡Nuevo récord!"; else -> "New record!" }
            /** Your best: {best} */
            fun best(best: Any): String = when (l) { 1 -> "Tu mejor: ${best}"; else -> "Your best: ${best}" }
            /** {count} days in a row */
            fun days(count: Int): String = when (l) { 1 -> if (count == 1) "${count} día seguido" else "${count} días seguidos"; else -> if (count == 1) "${count} day in a row" else "${count} days in a row" }
        }

        object Motion {
            /** Automatic */
            val auto: String get() = when (l) { 1 -> "Automáticas"; else -> "Automatic" }
            /** Follows your phone's setting. */
            val autoDetail: String get() = when (l) { 1 -> "Como lo pida tu teléfono."; else -> "Follows your phone's setting." }
            /** Reduced */
            val reduced: String get() = when (l) { 1 -> "Reducidas"; else -> "Reduced" }
            /** Short fades only, no movement. */
            val reducedDetail: String get() = when (l) { 1 -> "Solo fundidos cortos, sin movimiento."; else -> "Short fades only, no movement." }
            /** Off */
            val off: String get() = when (l) { 1 -> "Apagadas"; else -> "Off" }
            /** Everything appears instantly. */
            val offDetail: String get() = when (l) { 1 -> "Todo aparece al instante."; else -> "Everything appears instantly." }
        }

        object Calendar {
            /** {month} {day} */
            fun dayAndMonth(month: Any, day: Any): String = when (l) { 1 -> "${day} de ${month}"; else -> "${month} ${day}" }
            /** AM */
            val am: String get() = when (l) { 1 -> "a. m."; else -> "AM" }
            /** PM */
            val pm: String get() = when (l) { 1 -> "p. m."; else -> "PM" }
            /** January */
            val january: String get() = when (l) { 1 -> "enero"; else -> "January" }
            /** February */
            val february: String get() = when (l) { 1 -> "febrero"; else -> "February" }
            /** March */
            val march: String get() = when (l) { 1 -> "marzo"; else -> "March" }
            /** April */
            val april: String get() = when (l) { 1 -> "abril"; else -> "April" }
            /** May */
            val may: String get() = when (l) { 1 -> "mayo"; else -> "May" }
            /** June */
            val june: String get() = when (l) { 1 -> "junio"; else -> "June" }
            /** July */
            val july: String get() = when (l) { 1 -> "julio"; else -> "July" }
            /** August */
            val august: String get() = when (l) { 1 -> "agosto"; else -> "August" }
            /** September */
            val september: String get() = when (l) { 1 -> "septiembre"; else -> "September" }
            /** October */
            val october: String get() = when (l) { 1 -> "octubre"; else -> "October" }
            /** November */
            val november: String get() = when (l) { 1 -> "noviembre"; else -> "November" }
            /** December */
            val december: String get() = when (l) { 1 -> "diciembre"; else -> "December" }
            /** Jan */
            val januaryShort: String get() = when (l) { 1 -> "ene"; else -> "Jan" }
            /** Feb */
            val februaryShort: String get() = when (l) { 1 -> "feb"; else -> "Feb" }
            /** Mar */
            val marchShort: String get() = when (l) { 1 -> "mar"; else -> "Mar" }
            /** Apr */
            val aprilShort: String get() = when (l) { 1 -> "abr"; else -> "Apr" }
            /** May */
            val mayShort: String get() = when (l) { 1 -> "may"; else -> "May" }
            /** Jun */
            val juneShort: String get() = when (l) { 1 -> "jun"; else -> "Jun" }
            /** Jul */
            val julyShort: String get() = when (l) { 1 -> "jul"; else -> "Jul" }
            /** Aug */
            val augustShort: String get() = when (l) { 1 -> "ago"; else -> "Aug" }
            /** Sep */
            val septemberShort: String get() = when (l) { 1 -> "sep"; else -> "Sep" }
            /** Oct */
            val octoberShort: String get() = when (l) { 1 -> "oct"; else -> "Oct" }
            /** Nov */
            val novemberShort: String get() = when (l) { 1 -> "nov"; else -> "Nov" }
            /** Dec */
            val decemberShort: String get() = when (l) { 1 -> "dic"; else -> "Dec" }
            /** Sunday */
            val sunday: String get() = when (l) { 1 -> "domingo"; else -> "Sunday" }
            /** Monday */
            val monday: String get() = when (l) { 1 -> "lunes"; else -> "Monday" }
            /** Tuesday */
            val tuesday: String get() = when (l) { 1 -> "martes"; else -> "Tuesday" }
            /** Wednesday */
            val wednesday: String get() = when (l) { 1 -> "miércoles"; else -> "Wednesday" }
            /** Thursday */
            val thursday: String get() = when (l) { 1 -> "jueves"; else -> "Thursday" }
            /** Friday */
            val friday: String get() = when (l) { 1 -> "viernes"; else -> "Friday" }
            /** Saturday */
            val saturday: String get() = when (l) { 1 -> "sábado"; else -> "Saturday" }
            /** M */
            val mondayLetter: String get() = when (l) { 1 -> "L"; else -> "M" }
            /** T */
            val tuesdayLetter: String get() = when (l) { 1 -> "M"; else -> "T" }
            /** W */
            val wednesdayLetter: String get() = when (l) { 1 -> "M"; else -> "W" }
            /** T */
            val thursdayLetter: String get() = when (l) { 1 -> "J"; else -> "T" }
            /** F */
            val fridayLetter: String get() = when (l) { 1 -> "V"; else -> "F" }
            /** S */
            val saturdayLetter: String get() = when (l) { 1 -> "S"; else -> "S" }
            /** S */
            val sundayLetter: String get() = when (l) { 1 -> "D"; else -> "S" }
        }
    }

    object Drawing {
        /** Undo */
        val undo: String get() = when (l) { 1 -> "Deshacer"; else -> "Undo" }
        /** Redo */
        val redo: String get() = when (l) { 1 -> "Rehacer"; else -> "Redo" }
        /** Clear all */
        val clearAll: String get() = when (l) { 1 -> "Borrar todo"; else -> "Clear all" }
        /** More colors */
        val moreColors: String get() = when (l) { 1 -> "Más colores"; else -> "More colors" }
        /** Back to portrait */
        val backToPortrait: String get() = when (l) { 1 -> "Volver a vertical"; else -> "Back to portrait" }
        /** Outlined shapes */
        val outlined: String get() = when (l) { 1 -> "Figuras con contorno"; else -> "Outlined shapes" }
        /** Filled shapes */
        val filled: String get() = when (l) { 1 -> "Figuras rellenas"; else -> "Filled shapes" }
        object Tools {
            /** Pencil */
            val pen: String get() = when (l) { 1 -> "Lápiz"; else -> "Pencil" }
            /** Paint bucket */
            val fill: String get() = when (l) { 1 -> "Bote de pintura"; else -> "Paint bucket" }
            /** Eraser */
            val eraser: String get() = when (l) { 1 -> "Goma"; else -> "Eraser" }
            /** Line */
            val line: String get() = when (l) { 1 -> "Línea"; else -> "Line" }
            /** Rectangle */
            val rect: String get() = when (l) { 1 -> "Rectángulo"; else -> "Rectangle" }
            /** Circle */
            val oval: String get() = when (l) { 1 -> "Círculo"; else -> "Circle" }
            /** Triangle */
            val triangle: String get() = when (l) { 1 -> "Triángulo"; else -> "Triangle" }
            /** Move and zoom */
            val move: String get() = when (l) { 1 -> "Mover y acercar"; else -> "Move and zoom" }
            /** Shapes: {shape} */
            fun shapes(shape: Any): String = when (l) { 1 -> "Figuras: ${shape}"; else -> "Shapes: ${shape}" }
        }

        object Widths {
            /** Very thin */
            val veryFine: String get() = when (l) { 1 -> "Muy fino"; else -> "Very thin" }
            /** Thin */
            val fine: String get() = when (l) { 1 -> "Fino"; else -> "Thin" }
            /** Medium */
            val medium: String get() = when (l) { 1 -> "Mediano"; else -> "Medium" }
            /** Thick */
            val thick: String get() = when (l) { 1 -> "Grueso"; else -> "Thick" }
            /** Very thick */
            val veryThick: String get() = when (l) { 1 -> "Muy grueso"; else -> "Very thick" }
        }

        object Colors {
            /** Black */
            val black: String get() = when (l) { 1 -> "Negro"; else -> "Black" }
            /** Red */
            val red: String get() = when (l) { 1 -> "Rojo"; else -> "Red" }
            /** Green */
            val green: String get() = when (l) { 1 -> "Verde"; else -> "Green" }
            /** Yellow */
            val yellow: String get() = when (l) { 1 -> "Amarillo"; else -> "Yellow" }
            /** Blue */
            val blue: String get() = when (l) { 1 -> "Azul"; else -> "Blue" }
            /** Sky blue */
            val skyBlue: String get() = when (l) { 1 -> "Celeste"; else -> "Sky blue" }
            /** Orange */
            val orange: String get() = when (l) { 1 -> "Naranja"; else -> "Orange" }
            /** Brown */
            val brown: String get() = when (l) { 1 -> "Café"; else -> "Brown" }
            /** Pink */
            val pink: String get() = when (l) { 1 -> "Rosa"; else -> "Pink" }
            /** Purple */
            val purple: String get() = when (l) { 1 -> "Morado"; else -> "Purple" }
            /** Gray */
            val gray: String get() = when (l) { 1 -> "Gris"; else -> "Gray" }
            /** Light green */
            val lightGreen: String get() = when (l) { 1 -> "Verde claro"; else -> "Light green" }
        }

        object Picker {
            /** Pick any color */
            val title: String get() = when (l) { 1 -> "Elige cualquier color"; else -> "Pick any color" }
            /** Preview */
            val preview: String get() = when (l) { 1 -> "Así se ve"; else -> "Preview" }
            /** Recently used */
            val recent: String get() = when (l) { 1 -> "Los que usaste"; else -> "Recently used" }
            /** Slide the rainbow to pick the hue, and the square to make it lighter or darker. */
            val hint: String get() = when (l) { 1 -> "Desliza el arcoíris para el tono y el cuadro para hacerlo más claro u oscuro."; else -> "Slide the rainbow to pick the hue, and the square to make it lighter or darker." }
        }

        object Canvas {
            /** Blank canvas */
            val blank: String get() = when (l) { 1 -> "Lienzo en blanco"; else -> "Blank canvas" }
            /** Drawing */
            val drawing: String get() = when (l) { 1 -> "Dibujo"; else -> "Drawing" }
            /** View all */
            val viewAll: String get() = when (l) { 1 -> "Ver todo"; else -> "View all" }
            /** ⟳ PRO mode */
            val proMode: String get() = when (l) { 1 -> "⟳  Modo PRO"; else -> "⟳  PRO mode" }
            /** Figure built in parts */
            val builtInParts: String get() = when (l) { 1 -> "Figura armada por partes"; else -> "Figure built in parts" }
        }
    }

    object Home {
        /** Shortcuts */
        val shortcuts: String get() = when (l) { 1 -> "Accesos"; else -> "Shortcuts" }
        /** Looking for something else? */
        val closingTitle: String get() = when (l) { 1 -> "¿Buscas algo más?"; else -> "Looking for something else?" }
        object Hero {
            /** Welcome */
            val eyebrow: String get() = when (l) { 1 -> "Bienvenida"; else -> "Welcome" }
            /** Hello, {{user.firstName|good to see you}} */
            val title: String get() = when (l) { 1 -> "Hola, {{user.firstName|qué gusto verte}}"; else -> "Hello, {{user.firstName|good to see you}}" }
            /** The server builds this home screen. Replace it with your project's own. */
            val subtitle: String get() = when (l) { 1 -> "Este inicio lo arma el servidor. Cámbialo por lo de tu proyecto."; else -> "The server builds this home screen. Replace it with your project's own." }
        }

        object Nav {
            /** Home */
            val home: String get() = when (l) { 1 -> "Inicio"; else -> "Home" }
        }

        object All {
            /** Everything */
            val title: String get() = when (l) { 1 -> "Todo"; else -> "Everything" }
            /** Filter: profile, saved… */
            val filter: String get() = when (l) { 1 -> "Filtra: perfil, guardados…"; else -> "Filter: profile, saved…" }
            /** Most used */
            val mostUsed: String get() = when (l) { 1 -> "Lo que más usas"; else -> "Most used" }
            /** Your account */
            val account: String get() = when (l) { 1 -> "Tu cuenta"; else -> "Your account" }
        }
    }

    object Login {
        /** Good to see you */
        val title: String get() = when (l) { 1 -> "Qué bueno verte"; else -> "Good to see you" }
        /** Sign in to your account to continue. */
        val subtitle: String get() = when (l) { 1 -> "Entra con tu cuenta para continuar."; else -> "Sign in to your account to continue." }
        /** or with your email */
        val orWithEmail: String get() = when (l) { 1 -> "o con tu correo"; else -> "or with your email" }
        /** Enter your password */
        val passwordEmpty: String get() = when (l) { 1 -> "Ingresa tu contraseña"; else -> "Enter your password" }
        /** Sign in */
        val submit: String get() = when (l) { 1 -> "Entrar"; else -> "Sign in" }
        /** No account? Create one */
        val createAccount: String get() = when (l) { 1 -> "¿No tienes cuenta? Crea una"; else -> "No account? Create one" }
        /** What we do with your data: */
        val privacyLead: String get() = when (l) { 1 -> "Qué hacemos con tus datos: "; else -> "What we do with your data: " }
        /** Explore without an account */
        val explore: String get() = when (l) { 1 -> "Explorar sin cuenta"; else -> "Explore without an account" }
        /** Demo: {email} / {password} */
        fun demoHint(email: Any, password: Any): String = when (l) { 1 -> "Demo: ${email} / ${password}"; else -> "Demo: ${email} / ${password}" }
    }

    object Moderation {
        /** More options */
        val moreOptions: String get() = when (l) { 1 -> "Más opciones"; else -> "More options" }
        /** Report */
        val report: String get() = when (l) { 1 -> "Reportar"; else -> "Report" }
        /** Hide this person's posts */
        val hideAuthor: String get() = when (l) { 1 -> "Ocultar lo que publica esta persona"; else -> "Hide this person's posts" }
        object Hide {
            /** Hide this person's posts? */
            val title: String get() = when (l) { 1 -> "¿Ocultar lo que publica esta persona?"; else -> "Hide this person's posts?" }
            /** Whoever posted “{title}” ({author}). You won't see anything they post, at any branch. They won't be told, and you can undo it in Profile › Hidden content. */
            fun text(title: Any, author: Any): String = when (l) { 1 -> "Quien publicó «${title}» (${author}). Ya no verás nada de lo que publique, en ninguna sucursal. No se le avisa, y lo puedes deshacer en Perfil › Contenido oculto."; else -> "Whoever posted “${title}” (${author}). You won't see anything they post, at any branch. They won't be told, and you can undo it in Profile › Hidden content." }
            /** Hide */
            val confirm: String get() = when (l) { 1 -> "Ocultar"; else -> "Hide" }
        }

        object Reasons {
            /** Offensive or inappropriate */
            val offensive: String get() = when (l) { 1 -> "Ofensivo o inapropiado"; else -> "Offensive or inappropriate" }
            /** False or misleading */
            val misleading: String get() = when (l) { 1 -> "Falso o engañoso"; else -> "False or misleading" }
            /** Spam */
            val spam: String get() = when (l) { 1 -> "Spam"; else -> "Spam" }
            /** Other */
            val other: String get() = when (l) { 1 -> "Otro"; else -> "Other" }
        }

        object Sheet {
            /** What's wrong with “{title}”? Only the app's admins will see your report; the person who posted it won't know it was you. */
            fun question(title: Any): String = when (l) { 1 -> "¿Qué tiene de malo «${title}»? Solo los administradores de la app verán tu reporte; quien lo publicó no sabrá que fuiste tú."; else -> "What's wrong with “${title}”? Only the app's admins will see your report; the person who posted it won't know it was you." }
            /** Tell us more (optional) */
            val note: String get() = when (l) { 1 -> "Cuéntanos más (opcional)"; else -> "Tell us more (optional)" }
            /** Send */
            val send: String get() = when (l) { 1 -> "Enviar"; else -> "Send" }
            /** Thank you */
            val thanks: String get() = when (l) { 1 -> "Gracias"; else -> "Thank you" }
            /** We'll review it within 24 hours. In the meantime, you won't see it anymore. */
            val reviewing: String get() = when (l) { 1 -> "Lo revisamos en menos de 24 horas. Mientras tanto, ya no lo verás."; else -> "We'll review it within 24 hours. In the meantime, you won't see it anymore." }
        }

        object Errors {
            /** Couldn't send. Check your connection. */
            val sendFailed: String get() = when (l) { 1 -> "No se pudo enviar. Revisa tu conexión."; else -> "Couldn't send. Check your connection." }
            /** No server */
            val noServer: String get() = when (l) { 1 -> "Sin servidor"; else -> "No server" }
            /** Sign in to report. */
            val signInToReport: String get() = when (l) { 1 -> "Inicia sesión para reportar."; else -> "Sign in to report." }
            /** Couldn't report it: it may have already been removed. */
            val alreadyRemoved: String get() = when (l) { 1 -> "No se pudo reportar: puede que ya lo hayan quitado."; else -> "Couldn't report it: it may have already been removed." }
            /** Couldn't send your report. Try again. */
            val reportFailed: String get() = when (l) { 1 -> "No se pudo enviar el reporte. Inténtalo otra vez."; else -> "Couldn't send your report. Try again." }
            /** Couldn't do that: someone else already handled it, or it changed. Open the screen again. */
            val alreadyHandled: String get() = when (l) { 1 -> "No se pudo: alguien más ya lo atendió, o cambió. Vuelve a abrir la pantalla."; else -> "Couldn't do that: someone else already handled it, or it changed. Open the screen again." }
            /** Couldn't save. Try again. */
            val saveFailed: String get() = when (l) { 1 -> "No se pudo guardar. Inténtalo otra vez."; else -> "Couldn't save. Try again." }
        }

        object Content {
            /** Place: {place} */
            fun place(place: Any): String = when (l) { 1 -> "Lugar: ${place}"; else -> "Place: ${place}" }
            /** Button: {label} */
            fun button(label: Any): String = when (l) { 1 -> "Botón: ${label}"; else -> "Button: ${label}" }
            /** Removed while handling a report */
            val removedOnReport: String get() = when (l) { 1 -> "Quitado al atender un reporte"; else -> "Removed while handling a report" }
        }

        object Trash {
            /** You don't have permission to remove it. */
            val noPermission: String get() = when (l) { 1 -> "No tienes permiso para quitarlo."; else -> "You don't have permission to remove it." }
            /** Couldn't remove it ({code}). */
            fun removeFailed(code: Any): String = when (l) { 1 -> "No se pudo quitar (${code})."; else -> "Couldn't remove it (${code})." }
            /** Only an admin can see the trash. */
            val adminOnly: String get() = when (l) { 1 -> "Solo un admin ve la papelera."; else -> "Only an admin can see the trash." }
            /** Couldn't open the trash. */
            val openFailed: String get() = when (l) { 1 -> "No se pudo abrir la papelera."; else -> "Couldn't open the trash." }
            /** It's no longer in the trash. */
            val gone: String get() = when (l) { 1 -> "Ya no está en la papelera."; else -> "It's no longer in the trash." }
            /** There's already another one in its place, so it can't be restored. */
            val taken: String get() = when (l) { 1 -> "Ya hay otro en su lugar: no se puede restaurar."; else -> "There's already another one in its place, so it can't be restored." }
            /** Couldn't restore it: only an admin can. */
            val restoreAdminOnly: String get() = when (l) { 1 -> "No se pudo restaurar: solo un admin puede."; else -> "Couldn't restore it: only an admin can." }
            /** Couldn't restore it ({code}). */
            fun restoreFailed(code: Any): String = when (l) { 1 -> "No se pudo restaurar (${code})."; else -> "Couldn't restore it (${code})." }
            /** Couldn't delete it ({code}). */
            fun purgeFailed(code: Any): String = when (l) { 1 -> "No se pudo borrar (${code})."; else -> "Couldn't delete it (${code})." }
            /** Couldn't read it ({code}). */
            fun readFailed(code: Any): String = when (l) { 1 -> "No se pudo leer (${code})."; else -> "Couldn't read it (${code})." }
        }
    }

    object Notifications {
        /** Notices */
        val title: String get() = when (l) { 1 -> "Avisos"; else -> "Notices" }
        /** Notices for you */
        val forYou: String get() = when (l) { 1 -> "Avisos para ti"; else -> "Notices for you" }
        object Channels {
            /** Reminders */
            val reminders: String get() = when (l) { 1 -> "Recordatorios"; else -> "Reminders" }
            /** The reminders you set in the app. */
            val remindersDetail: String get() = when (l) { 1 -> "Los recordatorios que programas en la app."; else -> "The reminders you set in the app." }
            /** Notices from your branch, from your group, and general ones. */
            val noticesDetail: String get() = when (l) { 1 -> "Avisos de tu sucursal, de tu grupo y generales."; else -> "Notices from your branch, from your group, and general ones." }
        }

        object Step {
            /** Your experience */
            val eyebrow: String get() = when (l) { 1 -> "Tu experiencia"; else -> "Your experience" }
            /** Which notices do you get? */
            val title: String get() = when (l) { 1 -> "¿Qué avisos te llegan?"; else -> "Which notices do you get?" }
            /** Saved to your account. Change it anytime. */
            val detail: String get() = when (l) { 1 -> "Se guarda en tu cuenta. Lo cambias cuando quieras."; else -> "Saved to your account. Change it anytime." }
            /** Open phone settings */
            val openSettings: String get() = when (l) { 1 -> "Abrir ajustes del teléfono"; else -> "Open phone settings" }
            /** Saved, but your phone has notifications for {app} turned off, so they won't reach you. Turn them on in settings. */
            fun denied(app: Any): String = when (l) { 1 -> "Quedó guardado, pero tu teléfono tiene apagadas las notificaciones de ${app}: así no te llegan. Actívalas en los ajustes."; else -> "Saved, but your phone has notifications for ${app} turned off, so they won't reach you. Turn them on in settings." }
            /** General */
            val general: String get() = when (l) { 1 -> "Generales"; else -> "General" }
            /** What's announced to everyone */
            val generalDetail: String get() = when (l) { 1 -> "Lo que se anuncia para todos"; else -> "What's announced to everyone" }
            /** From your branch */
            val branch: String get() = when (l) { 1 -> "De tu sucursal"; else -> "From your branch" }
            /** What {branch} posts */
            fun branchDetail(branch: Any): String = when (l) { 1 -> "Lo que publique ${branch}"; else -> "What ${branch} posts" }
            /** Once you pick your branch */
            val branchNone: String get() = when (l) { 1 -> "Cuando elijas tu sucursal"; else -> "Once you pick your branch" }
            /** From your groups */
            val groups: String get() = when (l) { 1 -> "De tus grupos"; else -> "From your groups" }
            /** The groups you're in */
            val groupsDetail: String get() = when (l) { 1 -> "Los grupos en los que estás"; else -> "The groups you're in" }
            /** Once you're in a group */
            val groupsNone: String get() = when (l) { 1 -> "Cuando estés en un grupo"; else -> "Once you're in a group" }
            /** Couldn't save. Check your connection. */
            val saveFailed: String get() = when (l) { 1 -> "No se pudo guardar. Revisa tu conexión."; else -> "Couldn't save. Check your connection." }
            /** How they'll look */
            val preview: String get() = when (l) { 1 -> "Así te llegan"; else -> "How they'll look" }
        }

        object Sample {
            /** We open earlier this Saturday */
            val title: String get() = when (l) { 1 -> "Este sábado abrimos más temprano"; else -> "We open earlier this Saturday" }
            /** {name} · now */
            fun source(name: Any): String = when (l) { 1 -> "${name} · ahora"; else -> "${name} · now" }
            /** From 8:00 a.m. See you there. */
            val detail: String get() = when (l) { 1 -> "Desde las 8:00 a. m. Te esperamos."; else -> "From 8:00 a.m. See you there." }
        }

        object Summary {
            /** All */
            val all: String get() = when (l) { 1 -> "Todos"; else -> "All" }
            /** None */
            val none: String get() = when (l) { 1 -> "Ninguno"; else -> "None" }
            /** General and from your branch */
            val generalAndBranch: String get() = when (l) { 1 -> "Generales y de tu sucursal"; else -> "General and from your branch" }
            /** General and from your groups */
            val generalAndGroups: String get() = when (l) { 1 -> "Generales y de tus grupos"; else -> "General and from your groups" }
            /** From your branch and your groups */
            val branchAndGroups: String get() = when (l) { 1 -> "De tu sucursal y de tus grupos"; else -> "From your branch and your groups" }
        }
    }

    object Onboarding {
        /** Next → */
        val tourNext: String get() = when (l) { 1 -> "Siguiente  →"; else -> "Next  →" }
        /** Skip */
        val skip: String get() = when (l) { 1 -> "Saltar"; else -> "Skip" }
        /** New */
        val new: String get() = when (l) { 1 -> "Nuevo"; else -> "New" }
        /** New in {app} */
        fun newIn(app: Any): String = when (l) { 1 -> "Nuevo en ${app}"; else -> "New in ${app}" }
        /** Take a look */
        val seeIt: String get() = when (l) { 1 -> "Verlo"; else -> "Take a look" }
        /** Later */
        val later: String get() = when (l) { 1 -> "Después"; else -> "Later" }
        /** This week */
        val thisWeek: String get() = when (l) { 1 -> "Esta semana"; else -> "This week" }
        /** Earlier */
        val earlier: String get() = when (l) { 1 -> "Antes"; else -> "Earlier" }
        /** {month} {day} */
        fun shortDate(month: Any, day: Any): String = when (l) { 1 -> "${day} ${month}"; else -> "${month} ${day}" }
        /** {count} more updates · See everything new › */
        fun moreNews(count: Int): String = when (l) { 1 -> if (count == 1) "Hay 1 novedad más · Ver todo lo nuevo ›" else "Hay ${count} novedades más · Ver todo lo nuevo ›"; else -> if (count == 1) "1 more update · See everything new ›" else "${count} more updates · See everything new ›" }
    }

    object Profile {
        /** Your account */
        val accountTitle: String get() = when (l) { 1 -> "Tu cuenta"; else -> "Your account" }
        /** Got it */
        val gotIt: String get() = when (l) { 1 -> "Entendido"; else -> "Got it" }
        /** Yours */
        val yours: String get() = when (l) { 1 -> "Lo tuyo"; else -> "Yours" }
        object Layout {
            /** Change name */
            val changeName: String get() = when (l) { 1 -> "Cambiar nombre"; else -> "Change name" }
            /** Home */
            val home: String get() = when (l) { 1 -> "Inicio"; else -> "Home" }
            /** What are you looking for? */
            val searchHint: String get() = when (l) { 1 -> "¿Qué quieres encontrar?"; else -> "What are you looking for?" }
            /** Your branch */
            val branch: String get() = when (l) { 1 -> "Tu sucursal"; else -> "Your branch" }
            /** Your role */
            val role: String get() = when (l) { 1 -> "Tu función"; else -> "Your role" }
            /** Notices */
            val notices: String get() = when (l) { 1 -> "Avisos"; else -> "Notices" }
            /** The app */
            val app: String get() = when (l) { 1 -> "La app"; else -> "The app" }
        }

        object Options {
            /** My roles */
            val roles: String get() = when (l) { 1 -> "Mis funciones"; else -> "My roles" }
            /** Invite people and redeem codes */
            val rolesDetail: String get() = when (l) { 1 -> "Invitar y canjear códigos"; else -> "Invite people and redeem codes" }
            /** Help and contact */
            val help: String get() = when (l) { 1 -> "Ayuda y contacto"; else -> "Help and contact" }
            /** Privacy notice */
            val privacy: String get() = when (l) { 1 -> "Aviso de privacidad"; else -> "Privacy notice" }
            /** Download my data */
            val exportData: String get() = when (l) { 1 -> "Descargar mis datos"; else -> "Download my data" }
            /** A file with everything the app keeps about you. */
            val exportDataDetail: String get() = when (l) { 1 -> "Un archivo con todo lo que la app guarda de ti."; else -> "A file with everything the app keeps about you." }
            /** We couldn't gather your data. Check your connection and try again. */
            val exportFailed: String get() = when (l) { 1 -> "No pudimos juntar tus datos. Revisa tu conexión e inténtalo de nuevo."; else -> "We couldn't gather your data. Check your connection and try again." }
            /** My data in {app} */
            fun exportCaption(app: Any): String = when (l) { 1 -> "Mis datos en ${app}"; else -> "My data in ${app}" }
            /** my-data */
            val exportFileName: String get() = when (l) { 1 -> "mis-datos"; else -> "my-data" }
            /** Delete my account */
            val deleteAccount: String get() = when (l) { 1 -> "Borrar mi cuenta"; else -> "Delete my account" }
            /** Your profile, your branch, what you saved, and your roles. This can't be undone. */
            val deleteAccountDetail: String get() = when (l) { 1 -> "Tu perfil, tu sucursal, lo guardado y tus funciones. No se puede deshacer."; else -> "Your profile, your branch, what you saved, and your roles. This can't be undone." }
            /** {app} {version} · Content {release} */
            fun versionWithContent(app: Any, version: Any, release: Any): String = when (l) { 1 -> "${app} ${version} · Contenido ${release}"; else -> "${app} ${version} · Content ${release}" }
        }

        object Delete {
            /** Delete your account? */
            val title: String get() = when (l) { 1 -> "¿Borrar tu cuenta?"; else -> "Delete your account?" }
            /** Your profile, the branch you chose, what you saved, your reports, and your roles are deleted forever. The notices you posted in your branch stay. */
            val text: String get() = when (l) { 1 -> "Se borran para siempre tu perfil, la sucursal que elegiste, lo que guardaste, tus reportes y tus funciones. Los avisos que publicaste en tu sucursal se quedan."; else -> "Your profile, the branch you chose, what you saved, your reports, and your roles are deleted forever. The notices you posted in your branch stay." }
            /** Delete forever */
            val confirm: String get() = when (l) { 1 -> "Borrar para siempre"; else -> "Delete forever" }
            /** Deleting your account… */
            val working: String get() = when (l) { 1 -> "Borrando tu cuenta…"; else -> "Deleting your account…" }
            /** We couldn't delete your account. Check your connection and try again. */
            val failed: String get() = when (l) { 1 -> "No se pudo borrar la cuenta. Revisa tu conexión e intenta de nuevo."; else -> "We couldn't delete your account. Check your connection and try again." }
        }

        object Reauth {
            /** Confirm it's you */
            val title: String get() = when (l) { 1 -> "Confirma que eres tú"; else -> "Confirm it's you" }
            /** For your security, choose your Google account ({email}) again to delete your account. */
            fun google(email: Any): String = when (l) { 1 -> "Por seguridad, para borrar tu cuenta elige otra vez tu cuenta de Google (${email})."; else -> "For your security, choose your Google account (${email}) again to delete your account." }
            /** For your security, sign in with your Apple account again to delete your account. */
            val apple: String get() = when (l) { 1 -> "Por seguridad, para borrar tu cuenta entra otra vez con tu cuenta de Apple."; else -> "For your security, sign in with your Apple account again to delete your account." }
            /** For your security, enter your password to delete your account. */
            val password: String get() = when (l) { 1 -> "Por seguridad, para borrar tu cuenta escribe tu contraseña."; else -> "For your security, enter your password to delete your account." }
            /** Couldn't open Apple. Try again. */
            val appleFailed: String get() = when (l) { 1 -> "No se pudo abrir Apple. Intenta de nuevo."; else -> "Couldn't open Apple. Try again." }
            /** You can't sign in with Apple on this device. Do it from your iPhone. */
            val appleUnavailable: String get() = when (l) { 1 -> "En este dispositivo no se puede entrar con Apple. Hazlo desde tu iPhone."; else -> "You can't sign in with Apple on this device. Do it from your iPhone." }
            /** We didn't find any Google accounts on this phone. */
            val noGoogleAccount: String get() = when (l) { 1 -> "No encontramos cuentas de Google en este teléfono."; else -> "We didn't find any Google accounts on this phone." }
            /** Couldn't open Google. Try again. */
            val googleFailed: String get() = when (l) { 1 -> "No se pudo abrir Google. Intenta de nuevo."; else -> "Couldn't open Google. Try again." }
            /** You can't sign in with Google on this device. Do it from your phone. */
            val googleUnavailable: String get() = when (l) { 1 -> "En este dispositivo no se puede entrar con Google. Hazlo desde tu teléfono."; else -> "You can't sign in with Google on this device. Do it from your phone." }
            /** That password isn't right. */
            val wrongPassword: String get() = when (l) { 1 -> "La contraseña no es correcta."; else -> "That password isn't right." }
            /** That's not your account: choose the one you signed in with. */
            val wrongAccount: String get() = when (l) { 1 -> "Esa no es tu cuenta: elige la misma con la que entraste."; else -> "That's not your account: choose the one you signed in with." }
            /** We couldn't confirm it. Try again. */
            val failed: String get() = when (l) { 1 -> "No se pudo confirmar. Intenta de nuevo."; else -> "We couldn't confirm it. Try again." }
        }

        object Name {
            /** Your name */
            val title: String get() = when (l) { 1 -> "Tu nombre"; else -> "Your name" }
            /** This is how others see you on what you post. What you already posted keeps the name it had. */
            val note: String get() = when (l) { 1 -> "Así te ven los demás en lo que publiques. Lo que ya publicaste conserva el nombre de entonces."; else -> "This is how others see you on what you post. What you already posted keeps the name it had." }
            /** First and last name */
            val label: String get() = when (l) { 1 -> "Nombre y apellido"; else -> "First and last name" }
            /** Enter your name. */
            val empty: String get() = when (l) { 1 -> "Escribe tu nombre."; else -> "Enter your name." }
            /** Use up to {max} letters. */
            fun tooLong(max: Any): String = when (l) { 1 -> "Usa hasta ${max} letras."; else -> "Use up to ${max} letters." }
            /** We couldn't save your name. Try again. */
            val saveFailed: String get() = when (l) { 1 -> "No se pudo guardar tu nombre. Intenta de nuevo."; else -> "We couldn't save your name. Try again." }
        }

        object Guest {
            /** You're browsing as a guest */
            val eyebrow: String get() = when (l) { 1 -> "Estás como invitado"; else -> "You're browsing as a guest" }
            /** The content is for everyone. With an account, you also get: */
            val text: String get() = when (l) { 1 -> "El contenido es para todos. Con una cuenta, además:"; else -> "The content is for everyone. With an account, you also get:" }
            /** Choose your branch */
            val branchTitle: String get() = when (l) { 1 -> "Elige tu sucursal"; else -> "Choose your branch" }
            /** Its hours and notices on your home screen */
            val branchText: String get() = when (l) { 1 -> "Sus horarios y sus avisos en el inicio"; else -> "Its hours and notices on your home screen" }
            /** Save what interests you */
            val saveTitle: String get() = when (l) { 1 -> "Guarda lo que te interesa"; else -> "Save what interests you" }
            /** What you save follows you to any phone */
            val saveText: String get() = when (l) { 1 -> "Lo guardado te sigue a cualquier teléfono"; else -> "What you save follows you to any phone" }
            /** Your groups first */
            val groupsTitle: String get() = when (l) { 1 -> "Tus grupos primero"; else -> "Your groups first" }
            /** What's from your groups shows up first on your home screen */
            val groupsText: String get() = when (l) { 1 -> "Lo de tus grupos aparece antes en el inicio"; else -> "What's from your groups shows up first on your home screen" }
            /** Sign in */
            val signIn: String get() = when (l) { 1 -> "Iniciar sesión"; else -> "Sign in" }
            /** Create account */
            val createAccount: String get() = when (l) { 1 -> "Crear cuenta"; else -> "Create account" }
            /** It's free, and you can sign out whenever you want. */
            val footnote: String get() = when (l) { 1 -> "Es gratis y puedes cerrar sesión cuando quieras."; else -> "It's free, and you can sign out whenever you want." }
        }

        object Saved {
            /** {count} saved */
            fun rowSummary(count: Int): String = when (l) { 1 -> if (count == 0) "Artículos y páginas para volver a verlos" else if (count == 1) "1 guardado" else "${count} guardados"; else -> if (count == 0) "Articles and pages to come back to" else if (count == 1) "1 saved" else "${count} saved" }
            /** {count} saved */
            fun tileSummary(count: Int): String = when (l) { 1 -> if (count == 0) "Para volver a verlos" else if (count == 1) "1 guardado" else "${count} guardados"; else -> if (count == 0) "To come back to" else if (count == 1) "1 saved" else "${count} saved" }
            /** You haven't saved anything yet. Tap the save icon on an article or a screen to find it here. */
            val empty: String get() = when (l) { 1 -> "Aún no guardas nada. Toca el ícono de guardar en un artículo o una pantalla para encontrarlo aquí."; else -> "You haven't saved anything yet. Tap the save icon on an article or a screen to find it here." }
            /** Remove */
            val remove: String get() = when (l) { 1 -> "Quitar"; else -> "Remove" }
            /** Article */
            val article: String get() = when (l) { 1 -> "Artículo"; else -> "Article" }
            /** Page */
            val page: String get() = when (l) { 1 -> "Página"; else -> "Page" }
        }

        object News {
            /** New features and content */
            val rowSeen: String get() = when (l) { 1 -> "Funciones y contenido nuevos"; else -> "New features and content" }
            /** Unseen · features and content */
            val rowUnseen: String get() = when (l) { 1 -> "Sin ver · funciones y contenido"; else -> "Unseen · features and content" }
            /** Unseen */
            val tileUnseen: String get() = when (l) { 1 -> "Sin ver"; else -> "Unseen" }
            /** The latest in the app */
            val tileSeen: String get() = when (l) { 1 -> "Lo último de la app"; else -> "The latest in the app" }
            /** New: {title} */
            fun stripOne(title: Any): String = when (l) { 1 -> "Nuevo: ${title}"; else -> "New: ${title}" }
            /** {count} new things */
            fun stripMany(count: Int): String = when (l) { 1 -> "${count} cosas nuevas"; else -> "${count} new things" }
            /** {title} and {count} more */
            fun stripMore(count: Int, title: Any): String = when (l) { 1 -> if (count == 1) "${title} y 1 más" else "${title} y ${count} más"; else -> if (count == 1) "${title} and 1 more" else "${title} and ${count} more" }
            /** All */
            val filterAll: String get() = when (l) { 1 -> "Todo"; else -> "All" }
            /** Features */
            val filterFeatures: String get() = when (l) { 1 -> "Funciones"; else -> "Features" }
            /** Content */
            val filterContent: String get() = when (l) { 1 -> "Contenido"; else -> "Content" }
            /** A new feature shows here for a few weeks and new content for 30 days; what doesn't apply to your phone or your roles isn't shown. */
            val note: String get() = when (l) { 1 -> "Una función nueva sale unas semanas y el contenido nuevo 30 días; lo que no aplica a tu teléfono o a tus funciones no sale."; else -> "A new feature shows here for a few weeks and new content for 30 days; what doesn't apply to your phone or your roles isn't shown." }
            /** NEW FEATURE */
            val newFeature: String get() = when (l) { 1 -> "FUNCIÓN NUEVA"; else -> "NEW FEATURE" }
            /** NEW CONTENT */
            val newContent: String get() = when (l) { 1 -> "CONTENIDO NUEVO"; else -> "NEW CONTENT" }
            /** See it */
            val see: String get() = when (l) { 1 -> "Verlo"; else -> "See it" }
            /** You're all caught up */
            val upToDate: String get() = when (l) { 1 -> "Estás al día"; else -> "You're all caught up" }
            /** This is where you'll see what we add: new features and content. */
            val emptyText: String get() = when (l) { 1 -> "Aquí verás lo que agreguemos: funciones y contenido nuevos."; else -> "This is where you'll see what we add: new features and content." }
            /** Go to home › */
            val goHome: String get() = when (l) { 1 -> "Ir al inicio ›"; else -> "Go to home ›" }
        }

        object Hidden {
            /** Hidden content */
            val title: String get() = when (l) { 1 -> "Contenido oculto"; else -> "Hidden content" }
            /** You haven't hidden anything. On a notice or something someone posted, tap ⋯ to report it or to stop seeing what that person posts. */
            val empty: String get() = when (l) { 1 -> "No has ocultado nada. En un aviso o en algo que alguien publicó, toca ⋯ para reportarlo o para dejar de ver lo que publica esa persona."; else -> "You haven't hidden anything. On a notice or something someone posted, tap ⋯ to report it or to stop seeing what that person posts." }
            /** Only you stopped seeing it, and whoever posted it doesn't know. This list is saved on this phone. */
            val note: String get() = when (l) { 1 -> "Solo tú dejaste de verlo, y quien lo publicó no lo sabe. Esta lista se guarda en este teléfono."; else -> "Only you stopped seeing it, and whoever posted it doesn't know. This list is saved on this phone." }
            /** People */
            val people: String get() = when (l) { 1 -> "Personas"; else -> "People" }
            /** Posted “{title}” */
            fun postedBy(title: Any): String = when (l) { 1 -> "Quien publicó «${title}»"; else -> "Posted “${title}”" }
            /** What you reported */
            val reported: String get() = when (l) { 1 -> "Lo que reportaste"; else -> "What you reported" }
            /** Show again */
            val showAgain: String get() = when (l) { 1 -> "Volver a ver"; else -> "Show again" }
            /** Notice */
            val notice: String get() = when (l) { 1 -> "Aviso"; else -> "Notice" }
        }

        object Language {
            /** Language */
            val title: String get() = when (l) { 1 -> "Idioma"; else -> "Language" }
            /** The language the app speaks. Content that comes from your organization stays in the language it was written in. */
            val text: String get() = when (l) { 1 -> "El idioma en que te habla la app. Lo que publica tu organización se queda en el idioma en que lo escribieron."; else -> "The language the app speaks. Content that comes from your organization stays in the language it was written in." }
            /** Same as my phone */
            val phone: String get() = when (l) { 1 -> "El de mi teléfono"; else -> "Same as my phone" }
            /** The app follows your phone's language. */
            val phoneDetail: String get() = when (l) { 1 -> "La app sigue el idioma de tu teléfono."; else -> "The app follows your phone's language." }
        }

        object Theme {
            /** Appearance */
            val title: String get() = when (l) { 1 -> "Apariencia"; else -> "Appearance" }
            /** Light, dark, or whatever your phone uses. */
            val text: String get() = when (l) { 1 -> "Clara, oscura o como tengas tu teléfono."; else -> "Light, dark, or whatever your phone uses." }
            /** Same as my phone */
            val system: String get() = when (l) { 1 -> "Como mi teléfono"; else -> "Same as my phone" }
            /** The app changes when your phone does. */
            val systemDetail: String get() = when (l) { 1 -> "La app cambia cuando cambia tu teléfono."; else -> "The app changes when your phone does." }
            /** Light */
            val light: String get() = when (l) { 1 -> "Clara"; else -> "Light" }
            /** Dark */
            val dark: String get() = when (l) { 1 -> "Oscura"; else -> "Dark" }
        }

        object Animations {
            /** Animations */
            val title: String get() = when (l) { 1 -> "Animaciones"; else -> "Animations" }
            /** How much the app moves when you open a screen, tap a button, or change steps. Reading is never animated. */
            val text: String get() = when (l) { 1 -> "Cuánto se mueve la app al entrar a una pantalla, tocar un botón o cambiar de paso. La lectura nunca se anima."; else -> "How much the app moves when you open a screen, tap a button, or change steps. Reading is never animated." }
            /** If animations are off on your phone or you asked to reduce motion, the app respects that even if you choose automatic. */
            val systemNote: String get() = when (l) { 1 -> "Si en tu teléfono las animaciones están apagadas o pediste reducir el movimiento, la app lo respeta aunque elijas automáticas."; else -> "If animations are off on your phone or you asked to reduce motion, the app respects that even if you choose automatic." }
        }
    }

    object Push {
        /** You have a new role */
        val grantedTitle: String get() = when (l) { 1 -> "Ya tienes una función nueva"; else -> "You have a new role" }
        /** You are now {what}. */
        fun grantedBody(what: Any): String = when (l) { 1 -> "Ahora eres ${what}."; else -> "You are now ${what}." }
        /** One of your roles changed */
        val revokedTitle: String get() = when (l) { 1 -> "Cambió una de tus funciones"; else -> "One of your roles changed" }
        /** You are no longer {what}. */
        fun revokedBody(what: Any): String = when (l) { 1 -> "Ya no eres ${what}."; else -> "You are no longer ${what}." }
        /** New request */
        val requestTitle: String get() = when (l) { 1 -> "Nueva solicitud"; else -> "New request" }
        /** {who} is asking to be {what}. */
        fun requestBody(who: Any, what: Any): String = when (l) { 1 -> "${who} pide ser ${what}."; else -> "${who} is asking to be ${what}." }
        /** Someone */
        val someone: String get() = when (l) { 1 -> "Alguien"; else -> "Someone" }
        /** Your request was answered */
        val rejectedTitle: String get() = when (l) { 1 -> "Respondieron tu solicitud"; else -> "Your request was answered" }
        /** Your request to be {what} was not approved for now. */
        fun rejectedBody(what: Any): String = when (l) { 1 -> "Por ahora no se aprobó tu solicitud de ${what}."; else -> "Your request to be ${what} was not approved for now." }
    }

    object Register {
        /** Create your account */
        val title: String get() = when (l) { 1 -> "Crea tu cuenta"; else -> "Create your account" }
        /** or with your email */
        val orWithEmail: String get() = when (l) { 1 -> "o con tu correo"; else -> "or with your email" }
        /** Name */
        val name: String get() = when (l) { 1 -> "Nombre"; else -> "Name" }
        /** Enter your name */
        val nameEmpty: String get() = when (l) { 1 -> "Ingresa tu nombre"; else -> "Enter your name" }
        /** At least {min} characters */
        fun passwordTooShort(min: Any): String = when (l) { 1 -> "Mínimo ${min} caracteres"; else -> "At least ${min} characters" }
        /** Confirm password */
        val confirmPassword: String get() = when (l) { 1 -> "Confirmar contraseña"; else -> "Confirm password" }
        /** Passwords don't match */
        val passwordsDontMatch: String get() = when (l) { 1 -> "Las contraseñas no coinciden"; else -> "Passwords don't match" }
        /** We store your name and email for your account; anything else, only if you allow it. Read the */
        val privacyLead: String get() = when (l) { 1 -> "Guardamos tu nombre y correo para tu cuenta; lo demás, solo si lo autorizas. Lee el "; else -> "We store your name and email for your account; anything else, only if you allow it. Read the " }
        /** Create account */
        val submit: String get() = when (l) { 1 -> "Crear cuenta"; else -> "Create account" }
        /** Already have an account? Sign in */
        val haveAccount: String get() = when (l) { 1 -> "¿Ya tienes cuenta? Entra"; else -> "Already have an account? Sign in" }
    }

    object Roles {
        /** My roles */
        val title: String get() = when (l) { 1 -> "Mis funciones"; else -> "My roles" }
        /** Your roles */
        val yours: String get() = when (l) { 1 -> "Tus funciones"; else -> "Your roles" }
        /** Redeem a code */
        val redeemTitle: String get() = when (l) { 1 -> "Canjear un código"; else -> "Redeem a code" }
        /** Give a role */
        val giveTitle: String get() = when (l) { 1 -> "Dar una función"; else -> "Give a role" }
        /** Who has roles */
        val whoHasRoles: String get() = when (l) { 1 -> "Quién tiene funciones"; else -> "Who has roles" }
        /** Checking your roles… */
        val loading: String get() = when (l) { 1 -> "Revisando tus funciones…"; else -> "Checking your roles…" }
        /** We couldn't check your roles. Check your connection and come back here. */
        val unreachable: String get() = when (l) { 1 -> "No pudimos revisar tus funciones. Revisa tu conexión y vuelve a entrar aquí."; else -> "We couldn't check your roles. Check your connection and come back here." }
        /** You don't have any yet. If someone gave you a code, enter it below. */
        val none: String get() = when (l) { 1 -> "Todavía no tienes ninguna. Si alguien te pasó un código, escríbelo aquí abajo."; else -> "You don't have any yet. If someone gave you a code, enter it below." }
        /** Whoever gives you a role sends you a code of {length} letters and numbers. */
        fun redeemHelp(length: Any): String = when (l) { 1 -> "Quien te da una función te pasa un código de ${length} letras y números."; else -> "Whoever gives you a role sends you a code of ${length} letters and numbers." }
        /** Code */
        val code: String get() = when (l) { 1 -> "Código"; else -> "Code" }
        /** Redeem */
        val redeemAction: String get() = when (l) { 1 -> "Canjear"; else -> "Redeem" }
        /** Leave */
        val leaveAction: String get() = when (l) { 1 -> "Dejar"; else -> "Leave" }
        /** Remove */
        val removeAction: String get() = when (l) { 1 -> "Quitar"; else -> "Remove" }
        /** Create a code and send it to the person. It works once and expires in {days} days. */
        fun giveHelp(days: Any): String = when (l) { 1 -> "Crea un código y pásaselo a la persona. Sirve una sola vez y vence en ${days} días."; else -> "Create a code and send it to the person. It works once and expires in ${days} days." }
        /** Create code */
        val createCode: String get() = when (l) { 1 -> "Crear código"; else -> "Create code" }
        /** {place} · shared with you */
        fun sharedWithYou(place: Any): String = when (l) { 1 -> "${place} · la comparte contigo"; else -> "${place} · shared with you" }
        /** Code ready */
        val codeReady: String get() = when (l) { 1 -> "Código listo"; else -> "Code ready" }
        /** Share the code */
        val shareCode: String get() = when (l) { 1 -> "Pasar el código"; else -> "Share the code" }
        /** To be {role} at {place}. It works once and expires in {days} days. */
        fun codeFor(role: Any, place: Any, days: Any): String = when (l) { 1 -> "Para ser ${role} en ${place}. Sirve una sola vez y vence en ${days} días."; else -> "To be ${role} at ${place}. It works once and expires in ${days} days." }
        /** Your code to be {role} at {place} ({app}): {code} In the app: Profile › My roles › Redeem a code. It works once and expires in {days} days. */
        fun shareMessage(role: Any, place: Any, app: Any, code: Any, days: Any): String = when (l) { 1 -> "Tu código para ser ${role} en ${place} (${app}): ${code}\nEn la app: Perfil › Mis funciones › Canjear un código. Sirve una vez y vence en ${days} días."; else -> "Your code to be ${role} at ${place} (${app}): ${code}\nIn the app: Profile › My roles › Redeem a code. It works once and expires in ${days} days." }
        /** Done: you are now {role}. */
        fun nowYouAre(role: Any): String = when (l) { 1 -> "Listo: ahora eres ${role}."; else -> "Done: you are now ${role}." }
        /** You are no longer {role}. */
        fun youLeft(role: Any): String = when (l) { 1 -> "Dejaste de ser ${role}."; else -> "You are no longer ${role}." }
        /** Codes not yet redeemed */
        val pendingTitle: String get() = when (l) { 1 -> "Códigos sin canjear"; else -> "Codes not yet redeemed" }
        /** {role} · {place} */
        fun pendingRow(role: Any, place: Any): String = when (l) { 1 -> "${role} · ${place}"; else -> "${role} · ${place}" }
        /** expires today */
        val expiresToday: String get() = when (l) { 1 -> "vence hoy"; else -> "expires today" }
        /** Cancel */
        val cancelCode: String get() = when (l) { 1 -> "Cancelar"; else -> "Cancel" }
        /** That code no longer works. */
        val codeCancelled: String get() = when (l) { 1 -> "Ese código ya no sirve."; else -> "That code no longer works." }
        /** Tap one to choose where you are now. */
        val chooseWhere: String get() = when (l) { 1 -> "Toca una para elegir dónde estás ahora."; else -> "Tap one to choose where you are now." }
        /** You are here */
        val youAreHere: String get() = when (l) { 1 -> "Estás aquí"; else -> "You are here" }
        /** Now you are at: {role}. */
        fun nowAt(role: Any): String = when (l) { 1 -> "Ahora estás en: ${role}."; else -> "Now you are at: ${role}." }
        /** {name} no longer has that role. */
        fun memberRemoved(name: Any): String = when (l) { 1 -> "${name} ya no tiene esa función."; else -> "${name} no longer has that role." }
        /** {name} is now {role}. */
        fun memberChanged(name: Any, role: Any): String = when (l) { 1 -> "${name} ahora es ${role}."; else -> "${name} is now ${role}." }
        /** the organization */
        val anOrganization: String get() = when (l) { 1 -> "la organización"; else -> "the organization" }
        /** a branch */
        val aBranch: String get() = when (l) { 1 -> "una sucursal"; else -> "a branch" }
        /** a group */
        val aGroup: String get() = when (l) { 1 -> "un grupo"; else -> "a group" }
        object Request {
            /** Request a role */
            val title: String get() = when (l) { 1 -> "Solicitar una función"; else -> "Request a role" }
            /** Whoever can give it will see your name and your note, and will answer. */
            val help: String get() = when (l) { 1 -> "Quien puede darla verá tu nombre y tu nota, y te responderá."; else -> "Whoever can give it will see your name and your note, and will answer." }
            /** Request */
            val action: String get() = when (l) { 1 -> "Solicitar"; else -> "Request" }
            /** Request {role} at {place}? */
            fun askTitle(role: Any, place: Any): String = when (l) { 1 -> "¿Solicitar ${role} en ${place}?"; else -> "Request ${role} at ${place}?" }
            /** Note (optional) */
            val note: String get() = when (l) { 1 -> "Nota (opcional)"; else -> "Note (optional)" }
            /** {used} of {max} */
            fun noteLeft(used: Any, max: Any): String = when (l) { 1 -> "${used} de ${max}"; else -> "${used} of ${max}" }
            /** Send request */
            val send: String get() = when (l) { 1 -> "Enviar solicitud"; else -> "Send request" }
            /** Request sent. */
            val sent: String get() = when (l) { 1 -> "Solicitud enviada."; else -> "Request sent." }
            /** waiting for an answer */
            val waiting: String get() = when (l) { 1 -> "esperando respuesta"; else -> "waiting for an answer" }
            /** not approved for now */
            val rejected: String get() = when (l) { 1 -> "por ahora no se aprobó"; else -> "not approved for now" }
            /** you withdrew it */
            val withdrawn: String get() = when (l) { 1 -> "la retiraste"; else -> "you withdrew it" }
            /** you can request it again from {date}, {time} */
            fun again(date: Any, time: Any): String = when (l) { 1 -> "puedes volver a solicitarla desde el ${date}, ${time}"; else -> "you can request it again from ${date}, ${time}" }
            /** Withdraw */
            val withdraw: String get() = when (l) { 1 -> "Retirar"; else -> "Withdraw" }
            /** Withdraw your request? */
            val withdrawTitle: String get() = when (l) { 1 -> "¿Retirar tu solicitud?"; else -> "Withdraw your request?" }
            /** Nobody will answer it, and you won't be able to request it again right away. */
            val withdrawText: String get() = when (l) { 1 -> "Ya nadie la responderá, y no podrás volver a solicitarla enseguida."; else -> "Nobody will answer it, and you won't be able to request it again right away." }
            /** You withdrew your request. */
            val withdrawDone: String get() = when (l) { 1 -> "Retiraste tu solicitud."; else -> "You withdrew your request." }
            /** To request a role, first choose your branch. */
            val branchFirst: String get() = when (l) { 1 -> "Para solicitar una función, primero elige tu sucursal."; else -> "To request a role, first choose your branch." }
            /** Choose my branch */
            val chooseBranch: String get() = when (l) { 1 -> "Elegir mi sucursal"; else -> "Choose my branch" }
        }

        object Review {
            /** Requests to answer */
            val title: String get() = when (l) { 1 -> "Solicitudes por responder"; else -> "Requests to answer" }
            /** Approve */
            val approve: String get() = when (l) { 1 -> "Aprobar"; else -> "Approve" }
            /** Reject */
            val reject: String get() = when (l) { 1 -> "Rechazar"; else -> "Reject" }
            /** “{note}” */
            fun quoted(note: Any): String = when (l) { 1 -> "“${note}”"; else -> "“${note}”" }
            /** Reject {name}'s request? */
            fun rejectTitle(name: Any): String = when (l) { 1 -> "¿Rechazar la solicitud de ${name}?"; else -> "Reject ${name}'s request?" }
            /** They won't be {role} at {place}, and will have to wait before requesting it again. */
            fun rejectText(role: Any, place: Any): String = when (l) { 1 -> "No será ${role} en ${place} y tendrá que esperar para volver a solicitarla."; else -> "They won't be ${role} at ${place}, and will have to wait before requesting it again." }
            /** You rejected {name}'s request. */
            fun rejectDone(name: Any): String = when (l) { 1 -> "Rechazaste la solicitud de ${name}."; else -> "You rejected ${name}'s request." }
        }

        object Leave {
            /** Leave this role? */
            val title: String get() = when (l) { 1 -> "¿Dejar esta función?"; else -> "Leave this role?" }
            /** You will no longer be {role}. To have it again, someone will need to give you a new code. */
            fun text(role: Any): String = when (l) { 1 -> "Dejarás de ser ${role}. Para volver a serlo, alguien tendrá que darte un código nuevo."; else -> "You will no longer be ${role}. To have it again, someone will need to give you a new code." }
            /** Leave */
            val confirm: String get() = when (l) { 1 -> "Dejar"; else -> "Leave" }
        }

        /** expires in {count} days */
        fun expiresIn(count: Int): String = when (l) { 1 -> if (count == 1) "vence en ${count} día" else "vence en ${count} días"; else -> if (count == 1) "expires in ${count} day" else "expires in ${count} days" }
        object Cancel {
            /** Cancel this code? */
            val title: String get() = when (l) { 1 -> "¿Cancelar este código?"; else -> "Cancel this code?" }
            /** It will stop working. Whoever has it won't be able to redeem it. */
            val text: String get() = when (l) { 1 -> "Va a dejar de servir. Quien lo tenga ya no lo va a poder canjear."; else -> "It will stop working. Whoever has it won't be able to redeem it." }
            /** Cancel the code */
            val confirm: String get() = when (l) { 1 -> "Cancelar el código"; else -> "Cancel the code" }
            /** Keep it */
            val keep: String get() = when (l) { 1 -> "Dejarlo"; else -> "Keep it" }
        }

        object Change {
            /** Change */
            val action: String get() = when (l) { 1 -> "Cambiar"; else -> "Change" }
            /** Change {name}'s role? */
            fun title(name: Any): String = when (l) { 1 -> "¿Cambiar la función de ${name}?"; else -> "Change ${name}'s role?" }
            /** They will stop being {role} at {place} and become {newRole}. */
            fun text(role: Any, place: Any, newRole: Any): String = when (l) { 1 -> "Dejará de ser ${role} en ${place} y será ${newRole}."; else -> "They will stop being ${role} at ${place} and become ${newRole}." }
            /** They are {role} at {place}. Choose their new role: */
            fun pick(role: Any, place: Any): String = when (l) { 1 -> "Es ${role} en ${place}. Elige su nueva función:"; else -> "They are ${role} at ${place}. Choose their new role:" }
            /** Change */
            val confirm: String get() = when (l) { 1 -> "Cambiar"; else -> "Change" }
        }

        object Remove {
            /** Remove {name}? */
            fun title(name: Any): String = when (l) { 1 -> "¿Quitar a ${name}?"; else -> "Remove ${name}?" }
            /** They will no longer be {role} at {place}. You can give them the role again with a new code. */
            fun text(role: Any, place: Any): String = when (l) { 1 -> "Dejará de ser ${role} en ${place}. Puedes volver a darle la función con un código nuevo."; else -> "They will no longer be ${role} at ${place}. You can give them the role again with a new code." }
            /** Remove */
            val confirm: String get() = when (l) { 1 -> "Quitar"; else -> "Remove" }
        }

        object Errors {
            /** We couldn't cancel the code */
            val cancelFailed: String get() = when (l) { 1 -> "No pudimos cancelar el código"; else -> "We couldn't cancel the code" }
            /** You are the only person with this role here. Give it to someone else before you leave it. */
            val needsHandover: String get() = when (l) { 1 -> "Eres la única persona con esta función aquí. Dásela a alguien más antes de dejarla."; else -> "You are the only person with this role here. Give it to someone else before you leave it." }
            /** Roles need the server. */
            val needServer: String get() = when (l) { 1 -> "Las funciones necesitan el servidor."; else -> "Roles need the server." }
            /** You can't give that role there. */
            val cannotGiveThere: String get() = when (l) { 1 -> "No puedes dar esa función ahí."; else -> "You can't give that role there." }
            /** We couldn't create the code. Try again. */
            val createFailed: String get() = when (l) { 1 -> "No se pudo crear el código. Intenta de nuevo."; else -> "We couldn't create the code. Try again." }
            /** We couldn't create the code ({status}). */
            fun createFailedStatus(status: Any): String = when (l) { 1 -> "No se pudo crear el código (${status})."; else -> "We couldn't create the code (${status})." }
            /** That code is for getting into the app, not for a role. */
            val codeIsForAccess: String get() = when (l) { 1 -> "Ese código es para entrar a la app, no de una función."; else -> "That code is for getting into the app, not for a role." }
            /** That code is for a role this version doesn't know. Update the app. */
            val unknownRole: String get() = when (l) { 1 -> "Ese código es de una función que esta versión no conoce. Actualiza la app."; else -> "That code is for a role this version doesn't know. Update the app." }
            /** That code doesn't work. Ask for a new one. */
            val codeUseless: String get() = when (l) { 1 -> "Ese código no sirve. Pide uno nuevo."; else -> "That code doesn't work. Ask for a new one." }
            /** We couldn't use the code. It may have been used already, or your account doesn't have access yet. */
            val redeemForbidden: String get() = when (l) { 1 -> "No se pudo usar el código. Puede que ya lo hayan usado o que tu cuenta todavía no tenga acceso."; else -> "We couldn't use the code. It may have been used already, or your account doesn't have access yet." }
            /** That role no longer exists. */
            val roleGone: String get() = when (l) { 1 -> "Esa función ya no existe."; else -> "That role no longer exists." }
            /** That role doesn't say where it belongs. */
            val roleWithoutPlace: String get() = when (l) { 1 -> "Esa función no dice de dónde es."; else -> "That role doesn't say where it belongs." }
            /** We couldn't leave the role */
            val leaveFailed: String get() = when (l) { 1 -> "No se pudo dejar la función"; else -> "We couldn't leave the role" }
            /** We couldn't remove the role */
            val removeFailed: String get() = when (l) { 1 -> "No se pudo quitar la función"; else -> "We couldn't remove the role" }
            /** We couldn't change the role */
            val changeFailed: String get() = when (l) { 1 -> "No se pudo cambiar la función"; else -> "We couldn't change the role" }
            /** You can't change that role here. */
            val cannotChange: String get() = when (l) { 1 -> "No puedes cambiar esa función aquí."; else -> "You can't change that role here." }
            /** {problem}: you don't have permission, or it was no longer active. */
            fun becauseForbidden(problem: Any): String = when (l) { 1 -> "${problem}: no tienes permiso o ya no estaba vigente."; else -> "${problem}: you don't have permission, or it was no longer active." }
            /** {problem}: it no longer exists. */
            fun becauseGone(problem: Any): String = when (l) { 1 -> "${problem}: ya no existe."; else -> "${problem}: it no longer exists." }
            /** {problem} ({status}). */
            fun becauseStatus(problem: Any, status: Any): String = when (l) { 1 -> "${problem} (${status})."; else -> "${problem} (${status})." }
            /** We couldn't find that code. In the demo, only the codes you create here work. */
            val demoCodeNotFound: String get() = when (l) { 1 -> "No encontramos ese código. En la demostración solo sirven los que creas aquí mismo."; else -> "We couldn't find that code. In the demo, only the codes you create here work." }
            /** We couldn't send your request */
            val requestFailed: String get() = when (l) { 1 -> "No se pudo enviar tu solicitud"; else -> "We couldn't send your request" }
            /** We couldn't send your request. You may have to wait before requesting it again, or your account doesn't have access yet. */
            val requestForbidden: String get() = when (l) { 1 -> "No se pudo enviar tu solicitud. Puede que tengas que esperar para volver a pedirla o que tu cuenta todavía no tenga acceso."; else -> "We couldn't send your request. You may have to wait before requesting it again, or your account doesn't have access yet." }
            /** We couldn't withdraw your request */
            val withdrawFailed: String get() = when (l) { 1 -> "No se pudo retirar tu solicitud"; else -> "We couldn't withdraw your request" }
            /** We couldn't approve the request */
            val approveFailed: String get() = when (l) { 1 -> "No se pudo aprobar la solicitud"; else -> "We couldn't approve the request" }
            /** We couldn't reject the request */
            val rejectFailed: String get() = when (l) { 1 -> "No se pudo rechazar la solicitud"; else -> "We couldn't reject the request" }
            /** {problem}: it was already answered or withdrawn, or you don't have permission. */
            fun requestGone(problem: Any): String = when (l) { 1 -> "${problem}: ya la respondieron o la retiraron, o no tienes permiso."; else -> "${problem}: it was already answered or withdrawn, or you don't have permission." }
        }
    }

    object Scan {
        /** Scan the QR code */
        val title: String get() = when (l) { 1 -> "Escanear el QR"; else -> "Scan the QR code" }
        /** Point at the QR code */
        val hint: String get() = when (l) { 1 -> "Apunta al código QR"; else -> "Point at the QR code" }
        /** You'll get in as soon as it's read. */
        val note: String get() = when (l) { 1 -> "Entras en cuanto lo lea."; else -> "You'll get in as soon as it's read." }
        /** To scan, allow {app} to use the camera in Settings. You can also type the code. */
        fun cameraDenied(app: Any): String = when (l) { 1 -> "Para escanear, permite que ${app} use la cámara en Ajustes. También puedes escribir el código."; else -> "To scan, allow ${app} to use the camera in Settings. You can also type the code." }
        /** We couldn't open the camera. Type the code instead. */
        val cameraUnavailable: String get() = when (l) { 1 -> "No pudimos abrir la cámara. Escribe el código."; else -> "We couldn't open the camera. Type the code instead." }
    }

    object Share {
        /** Design */
        val design: String get() = when (l) { 1 -> "Diseño"; else -> "Design" }
        /** Design {number} */
        fun designNumber(number: Any): String = when (l) { 1 -> "Diseño ${number}"; else -> "Design ${number}" }
        /** Random */
        val random: String get() = when (l) { 1 -> "Al azar"; else -> "Random" }
        /** Image {page} of {total}, {name} */
        fun imageOf(page: Any, total: Any, name: Any): String = when (l) { 1 -> "Imagen ${page} de ${total}, ${name}"; else -> "Image ${page} of ${total}, ${name}" }
        /** {page} of {total} · {name} · swipe to see all {total} */
        fun carouselHint(page: Any, total: Any, name: Any): String = when (l) { 1 -> "${page} de ${total} · ${name} · desliza para ver las ${total}"; else -> "${page} of ${total} · ${name} · swipe to see all ${total}" }
        object Format {
            /** Story */
            val story: String get() = when (l) { 1 -> "Historia"; else -> "Story" }
            /** Square */
            val square: String get() = when (l) { 1 -> "Cuadrada"; else -> "Square" }
            /** Portrait */
            val portrait: String get() = when (l) { 1 -> "Vertical"; else -> "Portrait" }
        }
    }

    object Shell {
        object Update {
            /** Update {app} */
            fun title(app: Any): String = when (l) { 1 -> "Actualiza ${app}"; else -> "Update ${app}" }
            /** This version of the app no longer works properly. Update it to keep using {app}. */
            fun required(app: Any): String = when (l) { 1 -> "Esta versión de la app ya no funciona bien. Actualízala para seguir usando ${app}."; else -> "This version of the app no longer works properly. Update it to keep using ${app}." }
            /** This version of the app will stop working on {deadline}. Update before then to keep using {app}. */
            fun upcoming(deadline: Any, app: Any): String = when (l) { 1 -> "Esta versión de la app dejará de funcionar el ${deadline}. Actualízala antes para seguir usando ${app}."; else -> "This version of the app will stop working on ${deadline}. Update before then to keep using ${app}." }
            /** There's a new version of {app} */
            fun available(app: Any): String = when (l) { 1 -> "Hay una versión nueva de ${app}"; else -> "There's a new version of ${app}" }
            /** It brings improvements and fixes. Update when you can. */
            val availableDetail: String get() = when (l) { 1 -> "Trae mejoras y arreglos. Actualízala cuando puedas."; else -> "It brings improvements and fixes. Update when you can." }
            /** Update */
            val action: String get() = when (l) { 1 -> "Actualizar"; else -> "Update" }
            /** Not now */
            val notNow: String get() = when (l) { 1 -> "Ahora no"; else -> "Not now" }
            /** Later */
            val later: String get() = when (l) { 1 -> "Más tarde"; else -> "Later" }
            /** Look for it in your phone's app store. */
            val findInStore: String get() = when (l) { 1 -> "Búscala en la tienda de apps de tu teléfono."; else -> "Look for it in your phone's app store." }
            /** {count} days left */
            fun daysLeft(count: Int): String = when (l) { 1 -> if (count == 1) "Queda ${count} día" else "Quedan ${count} días"; else -> if (count == 1) "${count} day left" else "${count} days left" }
        }

        object Desktop {
            /** View */
            val viewMenu: String get() = when (l) { 1 -> "Ver"; else -> "View" }
            /** Refresh */
            val refresh: String get() = when (l) { 1 -> "Actualizar"; else -> "Refresh" }
        }
    }

    object Startup {
        /** Starting up */
        val starting: String get() = when (l) { 1 -> "Iniciando"; else -> "Starting up" }
        /** Getting your account ready */
        val preparing: String get() = when (l) { 1 -> "Preparando tu cuenta"; else -> "Getting your account ready" }
        /** We couldn't start: {what}. Check your connection and try again. */
        fun failed(what: Any): String = when (l) { 1 -> "No pudimos iniciar: ${what}. Revisa tu conexión e intenta de nuevo."; else -> "We couldn't start: ${what}. Check your connection and try again." }
    }

    object System {
        /** To scan a QR code. The image is not saved or sent anywhere. */
        val cameraUsage: String get() = when (l) { 1 -> "Para escanear un código QR. La imagen no se guarda ni se envía."; else -> "To scan a QR code. The image is not saved or sent anywhere." }
    }
}
