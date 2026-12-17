package dev.keel.feature.home.impl.dashboard

import dev.keel.foundation.common.Texts

/**
 * Home as a dashboard (`hub` chrome). [LAYOUT] is the packaged layout: the one shown if the server does not
 * respond (or there is no server yet), and the sample contract for the backend (`GET screens/home`).
 *
 * It is a neutral example for the project to replace with its own line of business: the cover, navigation, news
 * (`profile.news` slot, contributed by feature:profile), a grid of shortcuts and the "See all" closing.
 *
 * The texts come from [Texts] and [LAYOUT] is built every time it is requested: so it comes out in the language of the moment.
 */
internal object HomeDashboard {
    const val SCREEN_ID = "home"

    val LAYOUT: String get() = """
{
  "schemaVersion": 1,
  "chrome": {
    "type": "hub",
    "hero": {
      "id": "bienvenida",
      "media": {
        "type": "image"
      },
      "eyebrow": "${json(Texts.Home.Hero.eyebrow)}",
      "title": "${json(Texts.Home.Hero.title)}",
      "subtitle": "${json(Texts.Home.Hero.subtitle)}",
      "ctaLabel": "${json(Texts.Common.seeAll)}",
      "action": "all",
      "motif": "dots"
    },
    "nav": [
      {
        "id": "inicio",
        "title": "${json(Texts.Home.Nav.home)}",
        "icon": "home",
        "action": "top"
      }
    ],
    "navOverHero": true
  },
  "sections": [
    {
      "type": "slot",
      "id": "whats-new",
      "slot": "profile.news"
    },
    {
      "type": "tile_grid",
      "id": "accesos",
      "header": {
        "title": "${json(Texts.Home.shortcuts)}"
      },
      "layout": "apps",
      "tiles": [
        {
          "title": "${json(Texts.Common.yourProfile)}",
          "icon": "person",
          "action": "profile",
          "tone": "brand"
        },
        {
          "title": "${json(Texts.Common.saved)}",
          "icon": "bookmark",
          "action": "saved",
          "tone": "soft"
        },
        {
          "title": "${json(Texts.Common.whatsNew)}",
          "icon": "gift",
          "action": "profile/news",
          "tone": "soft"
        }
      ]
    },
    {
      "type": "next_link",
      "id": "ver-todo",
      "link": {
        "label": "${json(Texts.Common.seeAll)}",
        "title": "${json(Texts.Home.closingTitle)}",
        "action": "all",
        "layout": "closing"
      }
    }
  ]
}
""".trimIndent()
}

/** A text ready to go inside a layout string (JSON): it escapes the backslash and the quotes. */
internal fun json(text: String): String = text.replace("\\", "\\\\").replace("\"", "\\\"")
