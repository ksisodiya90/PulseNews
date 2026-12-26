package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.NewsRegion
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class LocalEditionType(val label: String) {
    CITY("Cities"),
    STATE("States"),
    REGION("Regions")
}

data class CityOption(
    val name: String,
    val state: String,
    val feeds: List<DiscoveredFeed>,
    val editionType: LocalEditionType = LocalEditionType.CITY
)

/**
 * Verified local editions directory spanning Cities, States, and Global/Indian Regions,
 * with automatic Google News Geo-RSS fallback for any custom city, state, or region worldwide.
 */
object LocalCityCatalog {

    private fun hinduCity(city: String, slug: String) = DiscoveredFeed(
        title = "The Hindu · $city",
        feedUrl = "https://www.thehindu.com/news/cities/$slug/feeder/default.rss",
        siteUrl = "https://www.thehindu.com/news/cities/$slug/",
        description = "Local reporting and civic updates from $city.",
        category = "Local",
        region = NewsRegion.LOCAL,
        cityName = city,
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=thehindu.com"
    )

    private fun hinduState(state: String, slug: String) = DiscoveredFeed(
        title = "The Hindu · $state",
        feedUrl = "https://www.thehindu.com/news/national/$slug/feeder/default.rss",
        siteUrl = "https://www.thehindu.com/news/national/$slug/",
        description = "Statewide politics, economy, and regional journalism from $state.",
        category = "Local",
        region = NewsRegion.LOCAL,
        cityName = state,
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=thehindu.com"
    )

    private fun toiCity(city: String, feedId: String) = DiscoveredFeed(
        title = "TOI · $city",
        feedUrl = "https://timesofindia.indiatimes.com/rssfeeds/$feedId.cms",
        siteUrl = "https://timesofindia.indiatimes.com/city/${city.lowercase()}",
        description = "Breaking local city news from $city.",
        category = "Local",
        region = NewsRegion.LOCAL,
        cityName = city,
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=timesofindia.indiatimes.com"
    )

    fun googleGeoCityFeed(place: String): DiscoveredFeed {
        val clean = place.trim()
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        return DiscoveredFeed(
            title = "Local News · $clean",
            feedUrl = "https://news.google.com/rss/headlines/section/geo/$encoded?hl=en-IN&gl=IN&ceid=IN:en",
            siteUrl = "https://news.google.com",
            description = "Live local headlines curated for $clean.",
            category = "Local",
            region = NewsRegion.LOCAL,
            cityName = clean,
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=news.google.com"
        )
    }

    val popularCities: List<CityOption> = listOf(
        CityOption("Bengaluru", "Karnataka", listOf(hinduCity("Bengaluru", "bangalore"), toiCity("Bengaluru", "-2128833038"))),
        CityOption("Mumbai", "Maharashtra", listOf(hinduCity("Mumbai", "mumbai"), toiCity("Mumbai", "-2128838597"))),
        CityOption("Delhi", "Delhi NCR", listOf(hinduCity("Delhi", "Delhi"), toiCity("Delhi", "-2128839596"))),
        CityOption("Hyderabad", "Telangana", listOf(hinduCity("Hyderabad", "Hyderabad"), googleGeoCityFeed("Hyderabad"))),
        CityOption("Chennai", "Tamil Nadu", listOf(hinduCity("Chennai", "chennai"), googleGeoCityFeed("Chennai"))),
        CityOption("Pune", "Maharashtra", listOf(toiCity("Pune", "-2128821991"), googleGeoCityFeed("Pune"))),
        CityOption("Kolkata", "West Bengal", listOf(hinduCity("Kolkata", "kolkata"), googleGeoCityFeed("Kolkata"))),
        CityOption("Ahmedabad", "Gujarat", listOf(toiCity("Ahmedabad", "-2128821153"), googleGeoCityFeed("Ahmedabad"))),
        CityOption("Jaipur", "Rajasthan", listOf(toiCity("Jaipur", "3012544"), googleGeoCityFeed("Jaipur"))),
        CityOption("Lucknow", "Uttar Pradesh", listOf(toiCity("Lucknow", "-2128819658"), googleGeoCityFeed("Lucknow"))),
        CityOption("Chandigarh", "Punjab & Haryana", listOf(toiCity("Chandigarh", "-2128816762"), googleGeoCityFeed("Chandigarh"))),
        CityOption("Kochi", "Kerala", listOf(hinduCity("Kochi", "Kochi"), toiCity("Kochi", "442002"))),
        CityOption("Coimbatore", "Tamil Nadu", listOf(hinduCity("Coimbatore", "Coimbatore"), googleGeoCityFeed("Coimbatore"))),
        CityOption("Thiruvananthapuram", "Kerala", listOf(hinduCity("Thiruvananthapuram", "Thiruvananthapuram"), googleGeoCityFeed("Thiruvananthapuram"))),
        CityOption("Indore", "Madhya Pradesh", listOf(googleGeoCityFeed("Indore"))),
        CityOption("Bhopal", "Madhya Pradesh", listOf(googleGeoCityFeed("Bhopal"))),
        CityOption("Noida", "Uttar Pradesh", listOf(googleGeoCityFeed("Noida"))),
        CityOption("Gurugram", "Haryana", listOf(googleGeoCityFeed("Gurugram"))),
        CityOption("Surat", "Gujarat", listOf(googleGeoCityFeed("Surat"))),
        CityOption("Patna", "Bihar", listOf(googleGeoCityFeed("Patna")))
    )

    val popularStates: List<CityOption> = listOf(
        CityOption("Karnataka", "State Edition", listOf(hinduState("Karnataka", "karnataka"), googleGeoCityFeed("Karnataka")), LocalEditionType.STATE),
        CityOption("Maharashtra", "State Edition", listOf(googleGeoCityFeed("Maharashtra"), toiCity("Mumbai", "-2128838597")), LocalEditionType.STATE),
        CityOption("Tamil Nadu", "State Edition", listOf(hinduState("Tamil Nadu", "tamil-nadu"), googleGeoCityFeed("Tamil Nadu")), LocalEditionType.STATE),
        CityOption("Kerala", "State Edition", listOf(hinduState("Kerala", "kerala"), googleGeoCityFeed("Kerala")), LocalEditionType.STATE),
        CityOption("Telangana", "State Edition", listOf(hinduState("Telangana", "telangana"), googleGeoCityFeed("Telangana")), LocalEditionType.STATE),
        CityOption("Andhra Pradesh", "State Edition", listOf(hinduState("Andhra Pradesh", "andhra-pradesh"), googleGeoCityFeed("Andhra Pradesh")), LocalEditionType.STATE),
        CityOption("Gujarat", "State Edition", listOf(googleGeoCityFeed("Gujarat")), LocalEditionType.STATE),
        CityOption("Rajasthan", "State Edition", listOf(googleGeoCityFeed("Rajasthan")), LocalEditionType.STATE),
        CityOption("Uttar Pradesh", "State Edition", listOf(googleGeoCityFeed("Uttar Pradesh")), LocalEditionType.STATE),
        CityOption("West Bengal", "State Edition", listOf(googleGeoCityFeed("West Bengal")), LocalEditionType.STATE),
        CityOption("Punjab", "State Edition", listOf(googleGeoCityFeed("Punjab")), LocalEditionType.STATE),
        CityOption("Madhya Pradesh", "State Edition", listOf(googleGeoCityFeed("Madhya Pradesh")), LocalEditionType.STATE)
    )

    val popularRegions: List<CityOption> = listOf(
        CityOption(
            name = "South India",
            state = "Karnataka, TN, Kerala, TS, AP",
            feeds = listOf(hinduState("Karnataka", "karnataka"), hinduState("Tamil Nadu", "tamil-nadu"), hinduState("Kerala", "kerala")),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "North India",
            state = "Delhi NCR, UP, Punjab, Rajasthan",
            feeds = listOf(hinduCity("Delhi", "Delhi"), googleGeoCityFeed("North India")),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "West India",
            state = "Maharashtra, Gujarat, Goa",
            feeds = listOf(hinduCity("Mumbai", "mumbai"), googleGeoCityFeed("Gujarat"), googleGeoCityFeed("Goa")),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "East & Northeast",
            state = "Bengal, Odisha, Assam, Bihar",
            feeds = listOf(hinduCity("Kolkata", "kolkata"), googleGeoCityFeed("Northeast India")),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "Asia-Pacific",
            state = "Regional Global Edition",
            feeds = listOf(
                DiscoveredFeed(
                    title = "BBC Asia",
                    feedUrl = "https://feeds.bbci.co.uk/news/world/asia/rss.xml",
                    siteUrl = "https://www.bbc.com/news/world/asia",
                    description = "Asia-Pacific headlines and reporting from BBC News.",
                    category = "Local",
                    region = NewsRegion.LOCAL,
                    cityName = "Asia-Pacific"
                )
            ),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "Europe",
            state = "Regional Global Edition",
            feeds = listOf(
                DiscoveredFeed(
                    title = "BBC Europe",
                    feedUrl = "https://feeds.bbci.co.uk/news/world/europe/rss.xml",
                    siteUrl = "https://www.bbc.com/news/world/europe",
                    description = "European regional headlines from BBC News.",
                    category = "Local",
                    region = NewsRegion.LOCAL,
                    cityName = "Europe"
                )
            ),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "Americas",
            state = "Regional Global Edition",
            feeds = listOf(
                DiscoveredFeed(
                    title = "BBC US & Canada",
                    feedUrl = "https://feeds.bbci.co.uk/news/world/us_and_canada/rss.xml",
                    siteUrl = "https://www.bbc.com/news/world/us_and_canada",
                    description = "North & South America news from BBC.",
                    category = "Local",
                    region = NewsRegion.LOCAL,
                    cityName = "Americas"
                )
            ),
            editionType = LocalEditionType.REGION
        ),
        CityOption(
            name = "Middle East",
            state = "Regional Global Edition",
            feeds = listOf(
                DiscoveredFeed(
                    title = "BBC Middle East",
                    feedUrl = "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml",
                    siteUrl = "https://www.bbc.com/news/world/middle_east",
                    description = "Middle East regional reporting from BBC News.",
                    category = "Local",
                    region = NewsRegion.LOCAL,
                    cityName = "Middle East"
                )
            ),
            editionType = LocalEditionType.REGION
        )
    )

    val allEditions: List<CityOption> = popularCities + popularStates + popularRegions

    fun editionsByType(type: LocalEditionType): List<CityOption> = when (type) {
        LocalEditionType.CITY -> popularCities
        LocalEditionType.STATE -> popularStates
        LocalEditionType.REGION -> popularRegions
    }

    fun feedsForCity(placeName: String): List<DiscoveredFeed> {
        val clean = placeName.trim()
        if (clean.isBlank()) return emptyList()
        val match = allEditions.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return match?.feeds ?: listOf(googleGeoCityFeed(clean))
    }
}
