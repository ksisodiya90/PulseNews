package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.DiscoveredFeed
import com.pulsenews.app.domain.model.NewsRegion
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class CityOption(
    val name: String,
    val state: String,
    val feeds: List<DiscoveredFeed>
)

/**
 * Verified local city RSS directory for major Indian cities, with automatic Google News
 * Geo-RSS fallback for any custom city worldwide.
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

    fun googleGeoCityFeed(city: String): DiscoveredFeed {
        val cleanCity = city.trim()
        val encoded = URLEncoder.encode(cleanCity, StandardCharsets.UTF_8.name())
        return DiscoveredFeed(
            title = "Local News · $cleanCity",
            feedUrl = "https://news.google.com/rss/headlines/section/geo/$encoded?hl=en-IN&gl=IN&ceid=IN:en",
            siteUrl = "https://news.google.com",
            description = "Live local headlines curated for $cleanCity.",
            category = "Local",
            region = NewsRegion.LOCAL,
            cityName = cleanCity,
            iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=news.google.com"
        )
    }

    val popularCities: List<CityOption> = listOf(
        CityOption(
            name = "Bengaluru",
            state = "Karnataka",
            feeds = listOf(hinduCity("Bengaluru", "bangalore"), toiCity("Bengaluru", "-2128833038"))
        ),
        CityOption(
            name = "Mumbai",
            state = "Maharashtra",
            feeds = listOf(hinduCity("Mumbai", "mumbai"), toiCity("Mumbai", "-2128838597"))
        ),
        CityOption(
            name = "Delhi",
            state = "Delhi NCR",
            feeds = listOf(hinduCity("Delhi", "Delhi"), toiCity("Delhi", "-2128839596"))
        ),
        CityOption(
            name = "Hyderabad",
            state = "Telangana",
            feeds = listOf(hinduCity("Hyderabad", "Hyderabad"), googleGeoCityFeed("Hyderabad"))
        ),
        CityOption(
            name = "Chennai",
            state = "Tamil Nadu",
            feeds = listOf(hinduCity("Chennai", "chennai"), googleGeoCityFeed("Chennai"))
        ),
        CityOption(
            name = "Pune",
            state = "Maharashtra",
            feeds = listOf(toiCity("Pune", "-2128821991"), googleGeoCityFeed("Pune"))
        ),
        CityOption(
            name = "Kolkata",
            state = "West Bengal",
            feeds = listOf(hinduCity("Kolkata", "kolkata"), googleGeoCityFeed("Kolkata"))
        ),
        CityOption(
            name = "Ahmedabad",
            state = "Gujarat",
            feeds = listOf(toiCity("Ahmedabad", "-2128821153"), googleGeoCityFeed("Ahmedabad"))
        ),
        CityOption(
            name = "Jaipur",
            state = "Rajasthan",
            feeds = listOf(toiCity("Jaipur", "3012544"), googleGeoCityFeed("Jaipur"))
        ),
        CityOption(
            name = "Lucknow",
            state = "Uttar Pradesh",
            feeds = listOf(toiCity("Lucknow", "-2128819658"), googleGeoCityFeed("Lucknow"))
        ),
        CityOption(
            name = "Chandigarh",
            state = "Punjab & Haryana",
            feeds = listOf(toiCity("Chandigarh", "-2128816762"), googleGeoCityFeed("Chandigarh"))
        ),
        CityOption(
            name = "Kochi",
            state = "Kerala",
            feeds = listOf(hinduCity("Kochi", "Kochi"), toiCity("Kochi", "442002"))
        ),
        CityOption(
            name = "Coimbatore",
            state = "Tamil Nadu",
            feeds = listOf(hinduCity("Coimbatore", "Coimbatore"), googleGeoCityFeed("Coimbatore"))
        ),
        CityOption(
            name = "Thiruvananthapuram",
            state = "Kerala",
            feeds = listOf(hinduCity("Thiruvananthapuram", "Thiruvananthapuram"), googleGeoCityFeed("Thiruvananthapuram"))
        ),
        CityOption(
            name = "Indore",
            state = "Madhya Pradesh",
            feeds = listOf(googleGeoCityFeed("Indore"))
        ),
        CityOption(
            name = "Bhopal",
            state = "Madhya Pradesh",
            feeds = listOf(googleGeoCityFeed("Bhopal"))
        ),
        CityOption(
            name = "Noida",
            state = "Uttar Pradesh",
            feeds = listOf(googleGeoCityFeed("Noida"))
        ),
        CityOption(
            name = "Gurugram",
            state = "Haryana",
            feeds = listOf(googleGeoCityFeed("Gurugram"))
        ),
        CityOption(
            name = "Surat",
            state = "Gujarat",
            feeds = listOf(googleGeoCityFeed("Surat"))
        ),
        CityOption(
            name = "Patna",
            state = "Bihar",
            feeds = listOf(googleGeoCityFeed("Patna"))
        )
    )

    fun feedsForCity(cityName: String): List<DiscoveredFeed> {
        val clean = cityName.trim()
        if (clean.isBlank()) return emptyList()
        val match = popularCities.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        return match?.feeds ?: listOf(googleGeoCityFeed(clean))
    }
}
