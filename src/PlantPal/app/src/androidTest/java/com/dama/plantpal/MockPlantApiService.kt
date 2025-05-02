package com.dama.plantpal

import android.content.ContentResolver
import android.net.Uri
import com.dama.plantpal.api.PlantApiServicesInterface
import org.koin.dsl.module

val testAppModule = module {
    single<PlantApiServicesInterface> { MockPlantApiService() }
}

class MockPlantApiService : PlantApiServicesInterface {
    override fun callPlantIdentificationAPI(imageBase64: String?): String? {
        return """{
          "access_token": "abcd",
          "model_version": "plant_id:4.0.2",
          "custom_id": null,
          "input": {
            "latitude": 49.207,
            "longitude": 16.608,
            "similar_images": true,
            "images": [
              "https://plant.id/media/imgs/0f6ed1169d8442319fda1f9987e4210f.jpg"
            ],
            "datetime": "2024-08-05T08:16:45.899943+00:00"
          },
          "result": {
            "is_plant": {
              "probability": 0.99096996,
              "threshold": 0.5,
              "binary": true
            },
            "classification": {
              "suggestions": [
                {
                  "id": "872243f84209c0c2",
                  "name": "Buddleja davidii",
                  "probability": 0.9892,
                  "similar_images": [
                    {
                      "id": "909f07fbf17c7dab80a175a1649173b24ae6adb6",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/909/f07fbf17c7dab80a175a1649173b24ae6adb6.jpeg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.758,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/909/f07fbf17c7dab80a175a1649173b24ae6adb6.small.jpeg"
                    },
                    {
                      "id": "808c7d58dabe9c3486549ea3e83de2fd9e86d581",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/808/c7d58dabe9c3486549ea3e83de2fd9e86d581.jpeg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.741,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/808/c7d58dabe9c3486549ea3e83de2fd9e86d581.small.jpeg"
                    }
                  ],
                  "details": {
                    "common_names": [
                      "orange-eyed butterfly-bush",
                      "Butterfly bush",
                      "summer lilac",
                      "orange-eye butterfly bush",
                      "Chinese Sagewood"
                    ],
                    "taxonomy": {
                      "class": "Magnoliopsida",
                      "genus": "Buddleja",
                      "order": "Lamiales",
                      "family": "Scrophulariaceae",
                      "phylum": "Tracheophyta",
                      "kingdom": "Plantae"
                    },
                    "url": "https://en.wikipedia.org/wiki/Buddleja_davidii",
                    "gbif_id": 3173338,
                    "inaturalist_id": 75916,
                    "rank": "species",
                    "description": {
                      "value": "Buddleja davidii (spelling variant Buddleia davidii), also called summer lilac, butterfly-bush, or orange eye, is a species of flowering plant in the family Scrophulariaceae, native to Sichuan and Hubei provinces in central China, and also Japan. It is widely used as an ornamental plant, and many named varieties are in cultivation. The genus was named Buddleja after Reverend Adam Buddle, an English botanist. The species name davidii honors the French missionary and explorer in China, Father Armand David, who was the first European to report the shrub. It was found near Ichang by Dr Augustine Henry about 1887 and sent to St Petersburg.  Another botanist-missionary in China, Jean-André Soulié, sent seed to the French nursery Vilmorin, and B. davidii entered commerce in the 1890s.B. davidii was accorded the RHS Award of Merit (AM) in 1898, and the Award of Garden Merit (AGM) in 1941.",
                      "citation": "https://en.wikipedia.org/wiki/Buddleja_davidii",
                      "license_name": "CC BY-SA 3.0",
                      "license_url": "https://creativecommons.org/licenses/by-sa/3.0/"
                    },
                    "synonyms": [
                      "Buddleia davidii",
                      "Buddleja davidii subsp. glabrescens",
                      "Buddleja davidii subsp. nanhoensis",
                      "Buddleja davidii subsp. veitchiana",
                      "Buddleja davidii var. alba",
                      "Buddleja davidii var. glabrescens",
                      "Buddleja davidii var. magnifera",
                      "Buddleja davidii var. magnifica",
                      "Buddleja davidii var. nanhoensis",
                      "Buddleja davidii var. superba",
                      "Buddleja davidii var. veitchiana",
                      "Buddleja davidii var. wilsonii",
                      "Buddleja delavayi var. tomentosa",
                      "Buddleja heliophila var. adenophora",
                      "Buddleja shaanxiensis",
                      "Buddleja shimidzuana",
                      "Buddleja striata",
                      "Buddleja striata var. zhouquensis",
                      "Buddleja variabilis",
                      "Buddleja variabilis subsp. nanhoensis",
                      "Buddleja variabilis subsp. prostrata",
                      "Buddleja variabilis subsp. superba",
                      "Buddleja variabilis subsp. veitchiana",
                      "Buddleja variabilis subsp. wilsonii",
                      "Buddleja variabilis var. magnifica",
                      "Buddleja variabilis var. nanhoensis",
                      "Buddleja variabilis var. prostrata",
                      "Buddleja variabilis var. superba",
                      "Buddleja variabilis var. veitchiana",
                      "Buddleja variabilis var. wilsonii",
                      "Buddleja veitchiana"
                    ],
                    "image": {
                      "value": "https://plant-id.ams3.cdn.digitaloceanspaces.com/knowledge_base/wikidata/f2a/f2a2bb3653d76b454d65fad5943923f3f16932e3.jpg",
                      "citation": "//commons.wikimedia.org/wiki/User:IKAl",
                      "license_name": "CC BY-SA 2.5",
                      "license_url": "https://creativecommons.org/licenses/by-sa/2.5/"
                    },
                    "edible_parts": null,
                    "watering": {
                      "max": 2,
                      "min": 2
                    },
                    "best_light_condition": "This plant thrives in full sun, needing at least six hours of direct sunlight each day to perform its best. It can tolerate partial shade, but too much shade can result in fewer flowers and a leggy growth habit. Planting it in a sunny spot will encourage robust growth and abundant blooms, making it a standout in any garden.",
                    "best_soil_type": "For optimal growth, this plant prefers well-drained soil that is moderately fertile. It can tolerate a range of soil types, including sandy, loamy, and clay soils, as long as there is good drainage. Adding organic matter like compost can improve soil fertility and structure, helping the plant to establish and thrive.",
                    "common_uses": "Common uses for this plant include ornamental landscaping and wildlife gardens. It is often used as a focal point in garden beds, borders, and as a hedge. Its ability to attract butterflies and bees makes it a valuable addition to pollinator gardens. Additionally, its cut flowers can be used in floral arrangements, adding a splash of color and fragrance to indoor spaces.",
                    "cultural_significance": "In various cultures, this plant is valued for its ornamental beauty and its ability to attract butterflies and other pollinators. It is often planted in butterfly gardens and is associated with themes of transformation and beauty. Its vibrant flowers and pleasant fragrance make it a popular choice in many gardens around the world.",
                    "toxicity": "This plant is considered mildly toxic to both humans and animals if ingested. It can cause stomach upset and other gastrointestinal issues. While it is not highly toxic, it is best to keep it out of reach of pets and children to prevent accidental ingestion. Always wash hands after handling the plant to avoid any potential skin irritation.",
                    "best_watering": "Watering this plant requires a balanced approach. It prefers well-drained soil and does not like to sit in water. Water it deeply but infrequently, allowing the soil to dry out between waterings. During the growing season, typically spring and summer, it may need more frequent watering, especially in hot, dry conditions. In contrast, reduce watering in the fall and winter when the plant is not actively growing.",
                    "language": "en",
                    "entity_id": "872243f84209c0c2"
                  }
                },
                {
                  "id": "3514ca9d9bfbba10",
                  "name": "Buddleja japonica",
                  "probability": 0.0108,
                  "similar_images": [
                    {
                      "id": "23054bfca484d221f66f172d03242896f1ea9cdb",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/230/54bfca484d221f66f172d03242896f1ea9cdb.jpeg",
                      "license_name": "CC BY-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-sa/4.0/",
                      "citation": "Valentina Diakovasiliou",
                      "similarity": 0.723,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/230/54bfca484d221f66f172d03242896f1ea9cdb.small.jpeg"
                    },
                    {
                      "id": "de6fb384640a6b498d452cd4da81f2cd52be41fe",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/de6/fb384640a6b498d452cd4da81f2cd52be41fe.jpeg",
                      "license_name": "CC BY 4.0",
                      "license_url": "https://creativecommons.org/licenses/by/4.0/",
                      "citation": "joffrey calvel",
                      "similarity": 0.697,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/de6/fb384640a6b498d452cd4da81f2cd52be41fe.small.jpeg"
                    }
                  ],
                  "details": {
                    "common_names": null,
                    "taxonomy": {
                      "class": "Magnoliopsida",
                      "genus": "Buddleja",
                      "order": "Lamiales",
                      "family": "Scrophulariaceae",
                      "phylum": "Tracheophyta",
                      "kingdom": "Plantae"
                    },
                    "url": "https://en.wikipedia.org/wiki/Buddleja_japonica",
                    "gbif_id": 4055769,
                    "inaturalist_id": 509187,
                    "rank": "species",
                    "description": {
                      "value": "Buddleja japonica is a deciduous shrub native to Honshu and Shikoku,  Japan, where it grows on mountain slopes amid scrub. The shrub was named and described by Hemsley in 1889, and introduced to Western cultivation in 1896.",
                      "citation": "https://en.wikipedia.org/wiki/Buddleja_japonica",
                      "license_name": "CC BY-SA 3.0",
                      "license_url": "https://creativecommons.org/licenses/by-sa/3.0/"
                    },
                    "synonyms": [
                      "Buddleja japonica f. albiflora"
                    ],
                    "image": {
                      "value": "https://plant-id.ams3.cdn.digitaloceanspaces.com/knowledge_base/wikidata/0a1/0a119525a9eac1ff4b5a745aec74191088216d4a.jpg",
                      "citation": "https://commons.wikimedia.org/wiki/File:Buddleja_japonica1.jpg",
                      "license_name": "CC BY-SA 3.0",
                      "license_url": "https://creativecommons.org/licenses/by-sa/3.0/"
                    },
                    "edible_parts": null,
                    "watering": null,
                    "best_light_condition": "This plant thrives in full sun to partial shade. It needs at least six hours of direct sunlight each day for optimal growth and flowering. If grown in partial shade, it may produce fewer flowers. However, it can tolerate some shade, especially in hotter climates where intense afternoon sun might be too harsh.",
                    "best_soil_type": "Well-draining soil is essential for healthy growth. A mix of loamy soil with some sand or perlite works well to ensure proper drainage. The soil should be rich in organic matter to provide necessary nutrients. Avoid heavy clay soils that retain too much moisture, as this can lead to root problems.",
                    "common_uses": "Common uses include planting in garden beds, borders, and as a part of mixed shrub plantings. It is also used in butterfly gardens to attract pollinators. The plant's flowers can be cut and used in floral arrangements. Additionally, it can serve as a decorative element in public parks and private gardens due to its attractive blooms.",
                    "cultural_significance": "In some cultures, this plant is valued for its ornamental beauty and is often used in gardens and landscapes. It is sometimes associated with attracting butterflies and other pollinators, making it a popular choice for butterfly gardens. Its flowers are also used in traditional floral arrangements.",
                    "toxicity": "This plant is generally considered non-toxic to both humans and animals. There are no known harmful effects if touched or ingested. However, it's always a good practice to supervise pets and children around any plant, as individual reactions can vary.",
                    "best_watering": "Watering should be done regularly but not excessively. The soil should be kept moist, especially during the growing season. It's important to let the top inch of soil dry out between waterings to prevent root rot. During the winter months, reduce the frequency of watering as the plant's growth slows down.",
                    "language": "en",
                    "entity_id": "3514ca9d9bfbba10"
                  }
                }
              ]
            }
          },
          "status": "COMPLETED",
          "sla_compliant_client": false,
          "sla_compliant_system": true,
          "created": 1722845805.899943,
          "completed": 1722845806.315829
        }"""
    }

    override fun callPlantHealthAPI(imageBase64: String?): String?{
        return """{
          "access_token": "56t1jquyA1hyfB4",
          "model_version": "plant_id:4.3.1",
          "custom_id": null,
          "input": {
            "latitude": 49.207,
            "longitude": 16.608,
            "similar_images": true,
            "health": "only",
            "images": [
              "https://plant.id/media/imgs/5dbe6d1eb07845a8b19d84031a72c03d.jpg"
            ],
            "datetime": "2025-03-25T12:18:39.423922+00:00"
          },
          "result": {
            "is_healthy": {
              "binary": false,
              "threshold": 0.525,
              "probability": 0.0420382022857666
            },
            "disease": {
              "suggestions": [
                {
                  "id": "765b06482c4e4ae9",
                  "name": "nutrient deficiency",
                  "probability": 0.8306,
                  "similar_images": [
                    {
                      "id": "6b9696028539a451a6f1bf7c236f2bdd28e9f3f4",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/6b9/696028539a451a6f1bf7c236f2bdd28e9f3f4.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.599,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/6b9/696028539a451a6f1bf7c236f2bdd28e9f3f4.small.jpg"
                    },
                    {
                      "id": "cbb3aac34fdd574cc5ff9f3b6713e425802b39e7",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/cbb/3aac34fdd574cc5ff9f3b6713e425802b39e7.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.565,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/cbb/3aac34fdd574cc5ff9f3b6713e425802b39e7.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "nutrient deficiency",
                    "description": "Nutrient deficiency is caused by a lack of macronutrients or micronutrients essential for the plant. This can be caused by insufficient amounts of nutrients in the soil or unsuitable conditions for nutrients uptake.",
                    "url": "https://www.missouribotanicalgarden.org/gardens-gardening/your-garden/help-for-the-home-gardener/advice-tips-resources/pests-and-problems/environmental/nutrients.aspx",
                    "treatment": {
                      "chemical": [
                        "Apply missing nutrients to the plant foliage (suitable for quick help). Follow the instructions on the chosen product to prevent excessive fertilizer usage.",
                        "Apply missing nutrients to the soil (suitable for long-term help). Follow the instructions on the chosen product to prevent excessive fertilizer usage."
                      ],
                      "biological": [
                        "Replant the plant into fresh soil rich in nutrients.",
                        "Add manure or compost to the soil."
                      ],
                      "prevention": [
                        "Apply fertilizer regularly. Fertilizing is especially important during spring and summer.",
                        "Change the soil regularly. Plants should be repotted when the soil is compacted, depleted of nutrients, and no longer retains water.",
                        "Choose suitable neighboring plants. Plants with similar nutrient requirements should not be planted close to each other."
                      ]
                    },
                    "classification": [
                      "Abiotic",
                      "nutrient-related issue"
                    ],
                    "common_names": null,
                    "cause": null,
                    "language": "en",
                    "entity_id": "765b06482c4e4ae9"
                  }
                },
                {
                  "id": "e5eed7f688efa59e",
                  "name": "water excess or uneven watering",
                  "probability": 0.6623,
                  "similar_images": [
                    {
                      "id": "81eef8a0953ad54472203dc5a9c1a6ea1790637b",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/81e/ef8a0953ad54472203dc5a9c1a6ea1790637b.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.684,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/81e/ef8a0953ad54472203dc5a9c1a6ea1790637b.small.jpg"
                    },
                    {
                      "id": "d4a7c9e0b7b8bb5fe1de7b86a0caba4bf77fc6de",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/d4a/7c9e0b7b8bb5fe1de7b86a0caba4bf77fc6de.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.635,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/d4a/7c9e0b7b8bb5fe1de7b86a0caba4bf77fc6de.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "water excess or uneven watering",
                    "description": "Water excess and uneven watering are abiotic disorders caused by inadequate watering. Water excess may lead to rotting of the roots due to lack of oxygen, and higher susceptibility to infection. Symptoms of over-watering include stunted growth, yellow and brown leaves, wilting and higher susceptibility to leaf burn.",
                    "url": "https://www.missouribotanicalgarden.org/gardens-gardening/your-garden/help-for-the-home-gardener/advice-tips-resources/pests-and-problems/environmental/overwatering.aspx",
                    "treatment": {
                      "biological": [
                        "Remove and discard moldy soil or replant the plant into fresh soil.",
                        "Remove your plant from the pot and inspect the roots. Prune and discard rotten roots (brown, mushy, stinky).",
                        "Select a flower pot with the appropriate size and material.",
                        "Temporarily move the plant to a more shady place (roots might be damaged and do not manage to supply the plant with water)."
                      ],
                      "prevention": [
                        "Improve soil drainage (e.g. by adding compost to the soil or rocks to the bottom of the pot). Ensure having drainage holes at the bottom of the pot."
                      ]
                    },
                    "classification": [
                      "Abiotic",
                      "water-related issue"
                    ],
                    "common_names": [
                      "overwatering"
                    ],
                    "cause": null,
                    "language": "en",
                    "entity_id": "e5eed7f688efa59e"
                  }
                },
                {
                  "id": "9218257b5a5f1180",
                  "name": "lack of light",
                  "probability": 0.4334,
                  "similar_images": [
                    {
                      "id": "2d26bebf1ef6ce0239f6f752b9946284c4cc6963",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/5/2d2/6bebf1ef6ce0239f6f752b9946284c4cc6963.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.682,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/5/2d2/6bebf1ef6ce0239f6f752b9946284c4cc6963.small.jpg"
                    },
                    {
                      "id": "5dd87015c39e1aaf566a2314b5300c77318772a5",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/5dd/87015c39e1aaf566a2314b5300c77318772a5.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.632,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/5dd/87015c39e1aaf566a2314b5300c77318772a5.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "lack of light",
                    "description": "Lack of light may lead to a leggy and weak appearance of the plant. Such plants often grow long internodes with smaller leaves, have stunted growth or the leaves become yellow.",
                    "url": "https://extension.umn.edu/planting-and-growing-guides/lighting-indoor-plants",
                    "treatment": {
                      "biological": [
                        "Use grow light to increase lightning.",
                        "Increase the spacing between plants."
                      ]
                    },
                    "classification": [
                      "Abiotic",
                      "light-related issue"
                    ],
                    "common_names": [
                      "light deficiency"
                    ],
                    "cause": null,
                    "language": "en",
                    "entity_id": "9218257b5a5f1180"
                  }
                },
                {
                  "id": "dbdc1966896977dd",
                  "name": "light excess",
                  "probability": 0.3087,
                  "similar_images": [
                    {
                      "id": "d27743cbba65bc0cb962dab7d8c25d5773b8fb9a",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/d27/743cbba65bc0cb962dab7d8c25d5773b8fb9a.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.64,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/d27/743cbba65bc0cb962dab7d8c25d5773b8fb9a.small.jpg"
                    },
                    {
                      "id": "0d19c89480f7963e143d3a0b2c18bdb932dbeeb0",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/0d1/9c89480f7963e143d3a0b2c18bdb932dbeeb0.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.571,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/0d1/9c89480f7963e143d3a0b2c18bdb932dbeeb0.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "light excess",
                    "description": "Too much light can be harmful, especially to shade-loving plants. The excess light energy is converted to heat and can cause damage to the plant. The plant develops symptoms such as yellow or brown spots on the foliage, yellowing of the leaves, brown crispy leaf edges or tips, and wilting. In serious cases, excess light leads to sunburn or sunscald.",
                    "url": null,
                    "treatment": {
                      "biological": [
                        "Shade the plant using shade net.",
                        "Do not remove the sunburned leaves until the risk of sunburn is minimalized. This will protect other parts of the plant from sunburn.",
                        "For trees: for better wound healing you may carefully remove any dead bark. Depending on the size of the wound, healing may take many years."
                      ],
                      "prevention": [
                        "For trees: paint the trunk and sun-exposed branches with white color. Make sure that the paint is not toxic to the plant.",
                        "For trees: wrap the trunk and sun-exposed branches with white-colored tree wrap strips. Remove the wrap in early spring so that the tree can grow."
                      ]
                    },
                    "classification": [
                      "Abiotic",
                      "light-related issue"
                    ],
                    "common_names": null,
                    "cause": null,
                    "language": "en",
                    "entity_id": "dbdc1966896977dd"
                  }
                },
                {
                  "id": "c6fbc333b227bd54",
                  "name": "water deficiency",
                  "probability": 0.2143,
                  "similar_images": [
                    {
                      "id": "aac01f4215431f1301e64c024884427f06bd2e84",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/aac/01f4215431f1301e64c024884427f06bd2e84.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.595,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/aac/01f4215431f1301e64c024884427f06bd2e84.small.jpg"
                    },
                    {
                      "id": "482fcbdda9340978fb99c5fe38eab6c166ee7a40",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/482/fcbdda9340978fb99c5fe38eab6c166ee7a40.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.523,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/482/fcbdda9340978fb99c5fe38eab6c166ee7a40.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "water deficiency",
                    "description": "Water deficiency is similar in its symptoms to over-watering and it is important to identify the cause. Symptoms include slow growth, wilting, discolored leaves and flowers, burning on edges of leaves. The affected plant can also suffer from disrupted nutrient uptake.",
                    "url": "https://www.missouribotanicalgarden.org/gardens-gardening/your-garden/help-for-the-home-gardener/advice-tips-resources/pests-and-problems/environmental/drought.aspx",
                    "treatment": {
                      "chemical": [
                        "You may apply hydrogel for plants to the soil to increase water retention capacity."
                      ],
                      "biological": [
                        "For potted plants: if the soil is really dry, you may immerse the whole pot in water and wait until the soil absorbs the water.",
                        "Replant the plant into a bigger pot, which has a higher retention capacity.",
                        "Temporarily move the plant to a more shady place (roots might be damaged and do not manage to supply the plant with water)."
                      ],
                      "prevention": [
                        "Mulch plants with a layer of organic mulch to reduce soil evaporation."
                      ]
                    },
                    "classification": [
                      "Abiotic",
                      "water-related issue"
                    ],
                    "common_names": [
                      "drought"
                    ],
                    "cause": null,
                    "language": "en",
                    "entity_id": "c6fbc333b227bd54"
                  }
                },
                {
                  "id": "af7b78782de52bd8",
                  "name": "senescence",
                  "probability": 0.1199,
                  "similar_images": [
                    {
                      "id": "629e28500262be9ea079492d2653c252be8f6308",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/629/e28500262be9ea079492d2653c252be8f6308.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.626,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/629/e28500262be9ea079492d2653c252be8f6308.small.jpg"
                    },
                    {
                      "id": "c76d621bb36b7634451471f62dd0457ca40906a8",
                      "url": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/c76/d621bb36b7634451471f62dd0457ca40906a8.jpg",
                      "license_name": "CC BY-NC-SA 4.0",
                      "license_url": "https://creativecommons.org/licenses/by-nc-sa/4.0/",
                      "citation": "FlowerChecker s.r.o.",
                      "similarity": 0.537,
                      "url_small": "https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/c76/d621bb36b7634451471f62dd0457ca40906a8.small.jpg"
                    }
                  ],
                  "details": {
                    "local_name": "senescence",
                    "description": "Senescence is a process of aging that can occur due to physiological aging or environmental stress.",
                    "url": "https://en.wikipedia.org/wiki/Plant_senescence",
                    "treatment": {
                      "biological": [
                        "Remove dead parts of the plant."
                      ],
                      "prevention": [
                        "Prevent plant stress by optimal watering, fertilizing and protection from sun and frost."
                      ]
                    },
                    "classification": [],
                    "common_names": [
                      "aging"
                    ],
                    "cause": null,
                    "language": "en",
                    "entity_id": "af7b78782de52bd8"
                  }
                }
              ],
              "question": {
                "text": "After watering, do the leaves remain wilted and soft instead of becoming firm?",
                "translation": "After watering, do the leaves remain wilted and soft instead of becoming firm?",
                "options": {
                  "yes": {
                    "suggestion_index": 1,
                    "entity_id": "e5eed7f688efa59e",
                    "name": "water excess or uneven watering",
                    "translation": "Yes"
                  },
                  "no": {
                    "suggestion_index": 0,
                    "entity_id": "765b06482c4e4ae9",
                    "name": "nutrient deficiency",
                    "translation": "No"
                  }
                }
              }
            },
            "is_plant": {
              "probability": 0.99337137,
              "threshold": 0.5,
              "binary": true
            }
          },
          "status": "COMPLETED",
          "sla_compliant_client": true,
          "sla_compliant_system": true,
          "created": 1742905119.423922,
          "completed": 1742905119.876707
        }"""
    }
    override fun callPlantBookAPI(plantName: String): String? {
        return """{
        "pid": "tulipa 'bastogne's parrot'",
        "display_pid": "Tulipa 'bastogne's parrot'",
        "alias": "tulip",
        "category": "Liliaceae, Tulipa",
        "max_light_mmol": 4500,
        "min_light_mmol": 2500,
        "max_light_lux": 30000,
        "min_light_lux": 2500,
        "max_temp": 32,
        "min_temp": 6,
        "max_env_humid": 80,
        "min_env_humid": 30,
        "max_soil_moist": 60,
        "min_soil_moist": 15,
        "max_soil_ec": 2000,
        "min_soil_ec": 350,
        "image_url": "https://opb-img.plantbook.io/tulipa%20%27bastogne%27s%20parrot%27.jpg"
    }"""
    }
    override fun uploadImageToS3(contentResolver: ContentResolver, uri: Uri, userId: String, nickname: String): String?{
        return "https://plantpal-2.s3.eu-north-1.amazonaws.com/chiea23-370-fig1.jpg"
    }

}