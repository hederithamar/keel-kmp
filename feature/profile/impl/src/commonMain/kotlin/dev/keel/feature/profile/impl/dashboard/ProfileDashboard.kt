package dev.keel.feature.profile.impl.dashboard

import dev.keel.foundation.common.Texts

/**
 * Profile assembled by the server: the flat blue hero edge to edge with your name, your branch below and "Change
 * name"; on scrolling, the top bar keeps your name. Below, the groups of the `profile.options` slot (see
 * `ProfileOptionsSlot`), in order of relevance: what is yours, your branch, your role, notices, the app and, last, the
 * account (sign out and delete).
 *
 * [LAYOUT] is the packaged one: the offline fallback of `screens/perfil.json`. If you publish one, **change both**.
 * Its texts come from `Texts` and are read every time it is requested (so it is not a fixed `val`): they carry no quotes.
 */
internal object ProfileDashboard {
    const val SCREEN_ID = "perfil"

    val LAYOUT: String get() = """
{
  "schemaVersion": 1,
  "chrome": {
    "type": "hub",
    "hero": {
      "id": "perfil",
      "media": {
        "type": "image"
      },
      "eyebrow": "${Texts.Common.yourProfile}",
      "title": "{{user.name|${Texts.Common.yourProfile}}}",
      "subtitle": "{{profile.lead|}}",
      "ctaLabel": null,
      "secondaryLabel": "${Texts.Profile.Layout.changeName}",
      "secondaryAction": "profile/name"
    },
    "location": {
      "label": "{{user.branch.name|}}"
    },
    "nav": [
      {
        "id": "inicio",
        "title": "${Texts.Profile.Layout.home}",
        "icon": "home",
        "action": "home"
      }
    ],
    "navSelected": "tu",
    "navOverHero": true,
    "bottomBar": {
      "search": {
        "hints": [
          "${Texts.Profile.Layout.searchHint}"
        ]
      }
    }
  },
  "sections": [
    {
      "type": "slot",
      "id": "lo-tuyo",
      "slot": "profile.options",
      "params": {
        "group": "yours",
        "title": "${Texts.Profile.yours}"
      }
    },
    {
      "type": "slot",
      "id": "tu-sucursal",
      "slot": "profile.options",
      "params": {
        "group": "branch",
        "title": "${Texts.Profile.Layout.branch}"
      }
    },
    {
      "type": "slot",
      "id": "servicio",
      "slot": "profile.options",
      "params": {
        "group": "service",
        "title": "${Texts.Profile.Layout.role}"
      }
    },
    {
      "type": "slot",
      "id": "notices",
      "slot": "profile.options",
      "params": {
        "group": "notices",
        "title": "${Texts.Profile.Layout.notices}"
      }
    },
    {
      "type": "slot",
      "id": "la-app",
      "slot": "profile.options",
      "params": {
        "group": "app",
        "title": "${Texts.Profile.Layout.app}"
      }
    },
    {
      "type": "slot",
      "id": "cuenta",
      "slot": "profile.options",
      "params": {
        "group": "account"
      }
    }
  ]
}
""".trimIndent()
}
