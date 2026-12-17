package dev.keel.feature.home.impl.dashboard

import dev.keel.foundation.common.Texts

/**
 * "All": everything the app has in grids of 4 (`tile_grid` with `apps` layout), with the "Filter" field of the simple
 * chrome and "What you use most" (the section with `usage`, which the app fills with what you open most). It opens with "See all"
 * at the end of home. [LAYOUT] is the packaged one; if the server publishes `screens/todo`, the server's wins.
 * The texts come from [Texts] and [LAYOUT] is built every time it is requested: so it comes out in the language of the moment.
 */
internal object AllDashboard {
    const val SCREEN_ID = "todo"

    val LAYOUT: String get() = """
{
  "schemaVersion": 1,
  "chrome": {
    "type": "simple",
    "title": "${json(Texts.Home.All.title)}",
    "filter": "${json(Texts.Home.All.filter)}"
  },
  "sections": [
    {
      "type": "tile_grid",
      "id": "mas-usadas",
      "header": {
        "title": "${json(Texts.Home.All.mostUsed)}"
      },
      "layout": "apps",
      "usage": true,
      "tiles": [
        {
          "title": "${json(Texts.Common.yourProfile)}",
          "icon": "person",
          "action": "profile",
          "tone": "brand"
        }
      ]
    },
    {
      "type": "tile_grid",
      "id": "tu-cuenta",
      "header": {
        "title": "${json(Texts.Home.All.account)}"
      },
      "layout": "apps",
      "tiles": [
        {
          "title": "${json(Texts.Common.yourProfile)}",
          "icon": "person",
          "action": "profile",
          "tone": "soft"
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
    }
  ]
}
""".trimIndent()
}
