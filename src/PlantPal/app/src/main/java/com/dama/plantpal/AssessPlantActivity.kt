package com.dama.plantpal

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import com.bumptech.glide.Glide
import com.dama.plantpal.PlantApiService.callPlantBookAPIwithAPIkey
import com.google.gson.Gson

class AssessPlantActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var identificationResults: TextView
    private lateinit var plantNames: TextView
    private lateinit var nickname: String
    private lateinit var userId: String
    private lateinit var IotId: String
    private lateinit var type: String

    private var currentSuggestionIndex = 0

    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            captureImage.setImageURI(captureImageURL)
            CoroutineScope(Dispatchers.IO).launch {
                analyzeImage(captureImageURL)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_check_identification)

        nickname = intent.getStringExtra("nickname") ?: ""
        userId = intent.getStringExtra("userId") ?: ""
        IotId = intent.getStringExtra("IotId")?: ""
        type = intent.getStringExtra("type")?: ""

        captureImage = findViewById(R.id.checkIdentificationImage)
        identificationResults = findViewById(R.id.IdentificationResults)
        plantNames = findViewById(R.id.plantNames)

        captureImageURL = createImageUri()
        cameraContract.launch(captureImageURL)
    }

    private fun initialiseHorizontalScrollView(imageUrls: List<String>) {
        val root: LinearLayout = findViewById(R.id.horizontal_gallery)
        root.removeAllViews()

        val horizontalScrollView = HorizontalScrollView(this)
        val layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        horizontalScrollView.layoutParams = layoutParams

        val linearLayout = LinearLayout(this)
        val linearParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        linearLayout.orientation = LinearLayout.HORIZONTAL
        linearLayout.layoutParams = linearParams
        linearLayout.setPadding(0, 0, 0, 0)

        horizontalScrollView.addView(linearLayout)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 0)

        for (imageUrl in imageUrls) {
            Log.d("ScrollViewDebug", "Loading image: $imageUrl")
            val imageView = ImageView(this)
            imageView.layoutParams = params
            imageView.scaleType = ImageView.ScaleType.FIT_CENTER
            imageView.setPadding(0, 0, 0, 0)

            Glide.with(this)
                .load(imageUrl)
                .override(500, 500)
                .into(imageView)

            linearLayout.addView(imageView)
        }

        root.addView(horizontalScrollView)
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "identification_check_photo.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun analyzeImage(imageUri: Uri) {
        lifecycleScope.launch {
            try {
                var ndviData = ""
                var plantBookData = ""
                val imageUrl = "https://plantpal-2.s3.eu-north-1.amazonaws.com/DEVELOPMENT/lJ0ADTq4ROVuGTSfkkywJNRqdFp2/3/1740871842800.jpg"

                val apiResponse = "{\"access_token\": \"6g3jNXiWi9wDtU0\", \"model_version\": \"plant_id:4.3.1\", \"custom_id\": null, \"input\": {\"latitude\": 49.207, \"longitude\": 16.608, \"similar_images\": true, \"images\": [\"https://plant.id/media/imgs/772349e8e91f4ad08ea8e317a88d934b.jpg\"], \"datetime\": \"2025-03-06T02:33:14.838601+00:00\"}, \"result\": {\"classification\": {\"suggestions\": [{\"id\": \"dcd4a65d78b82585\", \"name\": \"Rosa gallica\", \"probability\": 0.8234, \"similar_images\": [{\"id\": \"2eb7e7c10353441c4ddbd73a8a87840bf5d074ab\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/2eb/7e7c10353441c4ddbd73a8a87840bf5d074ab.jpeg\", \"license_name\": \"CC BY 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by/4.0/\", \"citation\": \"Mandy Wax\", \"similarity\": 0.817, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/2eb/7e7c10353441c4ddbd73a8a87840bf5d074ab.small.jpeg\"}, {\"id\": \"9128e7b158c60080a53c04adf6ba017e864611b2\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/912/8e7b158c60080a53c04adf6ba017e864611b2.jpeg\", \"license_name\": \"CC BY 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by/4.0/\", \"citation\": \"Casper Koch\", \"similarity\": 0.802, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/912/8e7b158c60080a53c04adf6ba017e864611b2.small.jpeg\"}], \"details\": {\"common_names\": [\"French rose\", \"Provence Rose\", \"Red Rose of Lancaster\", \"provincial rose\"], \"taxonomy\": {\"class\": \"Magnoliopsida\", \"genus\": \"Rosa\", \"order\": \"Rosales\", \"family\": \"Rosaceae\", \"phylum\": \"Tracheophyta\", \"kingdom\": \"Plantae\"}, \"url\": \"https://en.wikipedia.org/wiki/Rosa_gallica\", \"gbif_id\": 3002530, \"inaturalist_id\": 167982, \"rank\": \"species\", \"description\": {\"value\": \"Rosa gallica, the Gallic rose, French rose, or rose of Provins, is a species of flowering plant in the rose family, native to southern and central Europe eastwards to Turkey and the Caucasus. Rosa gallica was one of the first species of rose to be cultivated in central Europe. It is a parent of several important cultivars.\", \"citation\": \"https://en.wikipedia.org/wiki/Rosa_gallica\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"synonyms\": [\"Rosa arvina\", \"Rosa assimilis\", \"Rosa atropurpurea\", \"Rosa austriaca\", \"Rosa austriaca f. calida\", \"Rosa austriaca f. haplodonta\", \"Rosa austriaca f. pannonica\", \"Rosa austriaca f. pumila\", \"Rosa austriaca magnifica\", \"Rosa austriaca pygmaea\", \"Rosa austriaca var. atropurpurea\", \"Rosa austriaca var. calida\", \"Rosa austriaca var. cordifolia\", \"Rosa austriaca var. dearmata\", \"Rosa austriaca var. delanata\", \"Rosa austriaca var. elata\", \"Rosa austriaca var. flaccida\", \"Rosa austriaca var. fruticans\", \"Rosa austriaca var. haplodonta\", \"Rosa austriaca var. leiophylla\", \"Rosa austriaca var. magnifica\", \"Rosa austriaca var. officinalis\", \"Rosa austriaca var. pumila\", \"Rosa austriaca var. subglandulosa\", \"Rosa basilica\", \"Rosa belgica\", \"Rosa centifolia var. subnigra\", \"Rosa centifolia var. tricolor\", \"Rosa chrshanovskii\", \"Rosa cordata\", \"Rosa cordifolia\", \"Rosa cordifolia f. parvifolia\", \"Rosa cordifolia f. robustifolia\", \"Rosa cordifolia var. robinifolia\", \"Rosa crenatula\", \"Rosa crenulata\", \"Rosa czackiana\", \"Rosa elata\", \"Rosa flectidenta\", \"Rosa gallica agatha\", \"Rosa gallica armata\", \"Rosa gallica axmannii\", \"Rosa gallica burboniana\", \"Rosa gallica cordata\", \"Rosa gallica f. acuta\", \"Rosa gallica f. adenophora\", \"Rosa gallica f. anacantha\", \"Rosa gallica f. assimilis\", \"Rosa gallica f. atropurpurea\", \"Rosa gallica f. austriaca\", \"Rosa gallica f. baldensis\", \"Rosa gallica f. bestepensis\", \"Rosa gallica f. clavata\", \"Rosa gallica f. columnifera\", \"Rosa gallica f. cordata\", \"Rosa gallica f. delanata\", \"Rosa gallica f. elata\", \"Rosa gallica f. fejerdensis\", \"Rosa gallica f. flaccida\", \"Rosa gallica f. globulosa\", \"Rosa gallica f. grandicalyx\", \"Rosa gallica f. haplodonta\", \"Rosa gallica f. hispida\", \"Rosa gallica f. lagenoides\", \"Rosa gallica f. latisepala\", \"Rosa gallica f. liophylla\", \"Rosa gallica f. magnifica\", \"Rosa gallica f. marmorea\", \"Rosa gallica f. micropetala\", \"Rosa gallica f. mirabilis\", \"Rosa gallica f. muelleri\", \"Rosa gallica f. muscipula\", \"Rosa gallica f. napocensis\", \"Rosa gallica f. nervipilosa\", \"Rosa gallica f. officinalis\", \"Rosa gallica f. perparva\", \"Rosa gallica f. pilifolia\", \"Rosa gallica f. pseudolivescens\", \"Rosa gallica f. puberula\", \"Rosa gallica f. pumila\", \"Rosa gallica f. rubiformis\", \"Rosa gallica f. ruralis\", \"Rosa gallica f. schroeteri\", \"Rosa gallica f. semihaplodonta\", \"Rosa gallica f. srebrenicensis\", \"Rosa gallica f. stenotricha\", \"Rosa gallica f. subcrenata\", \"Rosa gallica f. subtomentella\", \"Rosa gallica f. typica\", \"Rosa gallica f. umbricola\", \"Rosa gallica f. versicolor\", \"Rosa gallica f. virescens\", \"Rosa gallica inermis\", \"Rosa gallica maheka\", \"Rosa gallica officinalis\", \"Rosa gallica proles cordata\", \"Rosa gallica proles gallorum\", \"Rosa gallica proles officinalis\", \"Rosa gallica proles rubra\", \"Rosa gallica pseudolivescens\", \"Rosa gallica pumila\", \"Rosa gallica rubiformis\", \"Rosa gallica subsp. austriaca\", \"Rosa gallica subsp. gallicosempervirens\", \"Rosa gallica subsp. geminata\", \"Rosa gallica subsp. leiostyla\", \"Rosa gallica subsp. pumila\", \"Rosa gallica subvar. elata\", \"Rosa gallica subvar. pseudolivescens\", \"Rosa gallica subvar. pumila\", \"Rosa gallica subvar. tridentina\", \"Rosa gallica valdearmata\", \"Rosa gallica var. agatha\", \"Rosa gallica var. armatissima\", \"Rosa gallica var. arvina\", \"Rosa gallica var. atropurpurea\", \"Rosa gallica var. austriaca\", \"Rosa gallica var. baldensis\", \"Rosa gallica var. basilica\", \"Rosa gallica var. calida\", \"Rosa gallica var. conditorum\", \"Rosa gallica var. copacensis\", \"Rosa gallica var. cordifolia\", \"Rosa gallica var. czackiana\", \"Rosa gallica var. eriostyla\", \"Rosa gallica var. fiorii\", \"Rosa gallica var. flaccida\", \"Rosa gallica var. floremarmoreo\", \"Rosa gallica var. gallica\", \"Rosa gallica var. genuina\", \"Rosa gallica var. grahovicensis\", \"Rosa gallica var. haplodonta\", \"Rosa gallica var. hispida\", \"Rosa gallica var. holosericea\", \"Rosa gallica var. hybrida\", \"Rosa gallica var. imitans\", \"Rosa gallica var. inaperta\", \"Rosa gallica var. inermis\", \"Rosa gallica var. irregularis\", \"Rosa gallica var. leiophylla\", \"Rosa gallica var. leiostyla\", \"Rosa gallica var. liostyla\", \"Rosa gallica var. macrantha\", \"Rosa gallica var. magnifica\", \"Rosa gallica var. mahesca\", \"Rosa gallica var. marmorea\", \"Rosa gallica var. multiplex\", \"Rosa gallica var. mutabilis\", \"Rosa gallica var. myriodonta\", \"Rosa gallica var. officinalis\", \"Rosa gallica var. oligacantha\", \"Rosa gallica var. pannonica\", \"Rosa gallica var. pantui\", \"Rosa gallica var. papaverina\", \"Rosa gallica var. plena\", \"Rosa gallica var. pontii\", \"Rosa gallica var. pulchella\", \"Rosa gallica var. pumila\", \"Rosa gallica var. pygmaea\", \"Rosa gallica var. ranunculus\", \"Rosa gallica var. regina\", \"Rosa gallica var. reinechei\", \"Rosa gallica var. remensis\", \"Rosa gallica var. remensis-violacea\", \"Rosa gallica var. rosamundi\", \"Rosa gallica var. rubiformis\", \"Rosa gallica var. rubra\", \"Rosa gallica var. ruralis\", \"Rosa gallica var. sabedensis\", \"Rosa gallica var. salivici\", \"Rosa gallica var. stenotricha\", \"Rosa gallica var. subglandulosa\", \"Rosa gallica var. subtomentella\", \"Rosa gallica var. tomentella\", \"Rosa gallica var. tomentosa\", \"Rosa gallica var. trichophylla\", \"Rosa gallica var. typica\", \"Rosa gallica var. variegata\", \"Rosa gallica var. velutiniflora\", \"Rosa gallica var. versicolor\", \"Rosa gallica var. virescens\", \"Rosa gallica var. vittata\", \"Rosa gallica versicolor\", \"Rosa gallica vulgaris\", \"Rosa grandiflora\", \"Rosa grossheimii\", \"Rosa heteracantha\", \"Rosa hispida\", \"Rosa holosericea\", \"Rosa homoacantha\", \"Rosa humilis\", \"Rosa hybrida\", \"Rosa krynkensis\", \"Rosa minimalis\", \"Rosa mirogojana\", \"Rosa mundii\", \"Rosa officinalis\", \"Rosa oligacantha\", \"Rosa olympica\", \"Rosa parviuscula\", \"Rosa pinnatifida\", \"Rosa portlandica\", \"Rosa provincialis\", \"Rosa provincialis alba\", \"Rosa provincialis blanda\", \"Rosa provincialis bullata\", \"Rosa provincialis hybrida\", \"Rosa provincialis multiplex\", \"Rosa provincialis nana\", \"Rosa provincialis parviflora\", \"Rosa provincialis regalis\", \"Rosa provincialis var. centifolia\", \"Rosa provincialis var. florepleno\", \"Rosa provincialis variegata\", \"Rosa pumila\", \"Rosa pumila f. delanata\", \"Rosa pumila var. hispida\", \"Rosa pumila var. holosericea\", \"Rosa pumila var. officinalis\", \"Rosa pumila var. pollinii\", \"Rosa pumila var. rosamundi\", \"Rosa pumila var. subnigra\", \"Rosa pumila var. tricolor\", \"Rosa pygmaea\", \"Rosa racemosa\", \"Rosa ratomsciana\", \"Rosa repens\", \"Rosa rhodani\", \"Rosa rhodanii\", \"Rosa rubiginosa var. imitans\", \"Rosa rubra\", \"Rosa rubra lucida\", \"Rosa ruralis\", \"Rosa schistosa\", \"Rosa subpygmaea\", \"Rosa sylvatica\", \"Rosa talijevii\", \"Rosa tauriae\", \"Rosa tenuis\", \"Rosa ucrainica\", \"Rosa umbrosa\", \"Rosa velutinaeflora\", \"Rosa velutiniflora\", \"Rosa velutiniflora f. dearmata\", \"Rosa versicolor\", \"Rosa virescens\", \"Rosa \\u00d7 centifolia var. provincialis\", \"Rosa \\u00d7 centifolia var. subnigra\", \"Rosa \\u00d7 centifolia var. tricolor\", \"Rosa \\u00d7 schleicheri var. rhodanii\", \"Rosaofficinalis\"], \"image\": {\"value\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/knowledge_base/wikidata/801/801dd9b13326b0e91af234e27f8e542acef38b14.jpg\", \"citation\": \"https://commons.wikimedia.org/wiki/File:Wild_Rosa_gallica_Romania.jpg\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"edible_parts\": [\"flowers\"], \"watering\": null, \"propagation_methods\": [\"cuttings\", \"seeds\", \"suckers\"], \"best_light_condition\": \"This plant thrives in full sun, requiring at least six hours of direct sunlight each day. It can tolerate partial shade, but too much shade can result in fewer blooms and weaker growth. If grown in a shaded area, ensure it still receives some direct sunlight, preferably in the morning. Adequate light is crucial for healthy growth and abundant flowering.\", \"best_soil_type\": \"The ideal soil for this plant is well-draining and rich in organic matter. A loamy soil with a slightly acidic to neutral pH (6.0 to 7.0) is best. If the soil is heavy clay or sandy, amend it with compost or well-rotted manure to improve its structure and fertility. Good drainage is essential to prevent root rot, so consider planting in raised beds or adding sand to improve drainage if necessary.\", \"common_uses\": \"Common uses include ornamental gardening, perfumery, and culinary applications. The flowers are often used in bouquets and floral arrangements due to their beauty and fragrance. The petals can be used to make rose water, essential oils, and even edible products like jams and teas. Additionally, the plant is sometimes used in traditional medicine for its purported health benefits.\", \"cultural_significance\": \"This plant has a rich cultural history, particularly in Europe. It has been cultivated for centuries and is often associated with historical gardens and traditional medicine. It was a favorite in medieval gardens and has been used in various cultural rituals and ceremonies. Its flowers have been symbols of love and beauty in literature and art.\", \"toxicity\": \"This plant is generally non-toxic to humans and animals. There are no known harmful effects from touching or ingesting its parts. However, it's always a good practice to supervise pets and children around garden plants to prevent any accidental ingestion of plant material. While not toxic, the thorns can cause physical injury, so handle with care.\", \"best_watering\": \"Watering should be done consistently but not excessively. It's important to keep the soil moist but not waterlogged. Water deeply once or twice a week, depending on the weather and soil conditions. During hot, dry periods, you may need to water more frequently. Early morning is the best time to water, as it allows the plant to absorb moisture before the heat of the day. Avoid overhead watering to prevent fungal diseases; instead, water at the base of the plant.\", \"language\": \"en\", \"entity_id\": \"dcd4a65d78b82585\"}}, {\"id\": \"ee0c4aa9159524fc\", \"name\": \"Rosa canina\", \"probability\": 0.0857, \"similar_images\": [{\"id\": \"82e1c445677e1dc24a2fbb65df25189628b41f43\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/82e/1c445677e1dc24a2fbb65df25189628b41f43.jpeg\", \"license_name\": \"CC BY 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by/4.0/\", \"citation\": \"unarayaenelmar\", \"similarity\": 0.721, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/82e/1c445677e1dc24a2fbb65df25189628b41f43.small.jpeg\"}, {\"id\": \"fa37fb224e3857f7d60c9f886f708fd550294c6a\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/fa3/7fb224e3857f7d60c9f886f708fd550294c6a.jpeg\", \"license_name\": \"CC BY 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by/4.0/\", \"citation\": \"Joseph Albanese\", \"similarity\": 0.696, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/fa3/7fb224e3857f7d60c9f886f708fd550294c6a.small.jpeg\"}], \"details\": {\"common_names\": [\"dog-rose\", \"canker rose\"], \"taxonomy\": {\"class\": \"Magnoliopsida\", \"genus\": \"Rosa\", \"order\": \"Rosales\", \"family\": \"Rosaceae\", \"phylum\": \"Tracheophyta\", \"kingdom\": \"Plantae\"}, \"url\": \"https://en.wikipedia.org/wiki/Rosa_canina\", \"gbif_id\": 3002461, \"inaturalist_id\": 55884, \"rank\": \"species\", \"description\": {\"value\": \"Rosa canina, commonly known as the dog rose, is a variable climbing, wild rose species native to Europe, northwest Africa, and western Asia.\", \"citation\": \"https://en.wikipedia.org/wiki/Rosa_canina\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"synonyms\": [\"Chavinia belgradensis\", \"Crepinia aciphylla\", \"Crepinia canina\", \"Crepinia psilophylla\", \"Rosa achburensis\", \"Rosa aciphylla\", \"Rosa aciphylloides\", \"Rosa actinodroma\", \"Rosa adenocalyx\", \"Rosa adscita\", \"Rosa afzeliana\", \"Rosa agraria\", \"Rosa albolutescens\", \"Rosa amansii\", \"Rosa ambigua\", \"Rosa analoga\", \"Rosa ancarensis\", \"Rosa arguta\", \"Rosa armata\", \"Rosa armoricana\", \"Rosa arnoldii\", \"Rosa arvensis var. biserrata\", \"Rosa aspernata\", \"Rosa aspratilis\", \"Rosa belgradensis\", \"Rosa biebersteiniana\", \"Rosa bourgeonensis\", \"Rosa bujedana\", \"Rosa calvatostyla\", \"Rosa calycina\", \"Rosa canina arnbergensis\", \"Rosa canina brachypetala\", \"Rosa canina discolor\", \"Rosa canina glaucoides\", \"Rosa canina glaucophylla\", \"Rosa canina karlovicensis\", \"Rosa canina krameri\", \"Rosa canina laxifolia\", \"Rosa canina laxiphylla\", \"Rosa canina lucorum\", \"Rosa canina mucronulata\", \"Rosa canina pedunculipilosa\", \"Rosa canina pseudodiscolor\", \"Rosa canina racemosula\", \"Rosa canina sanctamathiae\", \"Rosa canina semibiserrata\", \"Rosa canina sempervirens\", \"Rosa canina stmathiae\", \"Rosa canina subglaucina\", \"Rosa canina subsp. cariotii\", \"Rosa canina subsp. catalaunica\", \"Rosa canina subsp. dumalis\", \"Rosa canina subsp. flexibilis\", \"Rosa canina subsp. glabra\", \"Rosa canina subsp. glabrescens\", \"Rosa canina subsp. globularis\", \"Rosa canina subsp. keissleriana\", \"Rosa canina subsp. lutetiana\", \"Rosa canina subsp. nitens\", \"Rosa canina subsp. sarmentacea\", \"Rosa canina subsp. senticosa\", \"Rosa canina subsp. sepium\", \"Rosa canina subsp. spuria\", \"Rosa canina subsp. squarrosa\", \"Rosa canina subsp. subdumetorum\", \"Rosa canina subsp. surculosa\", \"Rosa canina subsp. virens\", \"Rosa canina subsp. vulgaris\", \"Rosa canina var. afzeliana\", \"Rosa canina var. angustifolia\", \"Rosa canina var. armidae\", \"Rosa canina var. armidii\", \"Rosa canina var. arnbergensis\", \"Rosa canina var. belgradensis\", \"Rosa canina var. blondeauana\", \"Rosa canina var. brachypetala\", \"Rosa canina var. caesia\", \"Rosa canina var. decipiens\", \"Rosa canina var. desmata\", \"Rosa canina var. dilucida\", \"Rosa canina var. dumetorum\", \"Rosa canina var. edita\", \"Rosa canina var. exilis\", \"Rosa canina var. fallens\", \"Rosa canina var. flavidifolia\", \"Rosa canina var. flexibilis\", \"Rosa canina var. frondosa\", \"Rosa canina var. frutetorum\", \"Rosa canina var. glaberrima\", \"Rosa canina var. glabra\", \"Rosa canina var. glauca\", \"Rosa canina var. glaucescens\", \"Rosa canina var. globosa\", \"Rosa canina var. hirtella\", \"Rosa canina var. inermis\", \"Rosa canina var. intercedens\", \"Rosa canina var. krameri\", \"Rosa canina var. leucantha\", \"Rosa canina var. libertiae\", \"Rosa canina var. libertii\", \"Rosa canina var. lutetiana\", \"Rosa canina var. mairei\", \"Rosa canina var. mandonii\", \"Rosa canina var. mucronulata\", \"Rosa canina var. myrtilloides\", \"Rosa canina var. nemophila\", \"Rosa canina var. nervulosa\", \"Rosa canina var. nitens\", \"Rosa canina var. nitida\", \"Rosa canina var. opaca\", \"Rosa canina var. pseudoblondeana\", \"Rosa canina var. pubescens\", \"Rosa canina var. racemulosa\", \"Rosa canina var. ramosissima\", \"Rosa canina var. schottiana\", \"Rosa canina var. splendens\", \"Rosa canina var. spuria\", \"Rosa canina var. squarrosa\", \"Rosa canina var. subcylindrica\", \"Rosa canina var. subglaucina\", \"Rosa canina var. subinermis\", \"Rosa canina var. substylosa\", \"Rosa canina var. superba\", \"Rosa canina var. surculosa\", \"Rosa canina var. sylvestris\", \"Rosa canina var. syntrichostyla\", \"Rosa canina var. szliacsensis\", \"Rosa canina var. transitoria\", \"Rosa canina var. umbellata\", \"Rosa canina var. vinealis\", \"Rosa canina var. virens\", \"Rosa canina var. vulgaris\", \"Rosa canina vinealis\", \"Rosa caninella\", \"Rosa caucasea\", \"Rosa caucasica\", \"Rosa caucasica var. lindleyana\", \"Rosa chaboissaei\", \"Rosa ciliato-sepala\", \"Rosa ciliopetala\", \"Rosa cladoleia\", \"Rosa communis\", \"Rosa communis subsp. canina\", \"Rosa communis var. analoga\", \"Rosa communis var. augustodinensis\", \"Rosa communis var. caerulescens\", \"Rosa communis var. coerulescens\", \"Rosa communis var. ellipsoides\", \"Rosa communis var. glabrata\", \"Rosa communis var. globosa\", \"Rosa communis var. globularis\", \"Rosa communis var. mollardiana\", \"Rosa communis var. oxyphylla\", \"Rosa communis var. pseudoravaudii\", \"Rosa communis var. sublaxa\", \"Rosa condensata\", \"Rosa controversa\", \"Rosa cuneata\", \"Rosa curticola\", \"Rosa desvauxii\", \"Rosa didoensis\", \"Rosa dilucida\", \"Rosa disparilis\", \"Rosa dollineriana\", \"Rosa dolosa\", \"Rosa dumalis subsp. afzeliana\", \"Rosa dumosa\", \"Rosa edita\", \"Rosa eriostyla\", \"Rosa exilis\", \"Rosa fallax\", \"Rosa fallens\", \"Rosa firma\", \"Rosa firmula\", \"Rosa fissispina\", \"Rosa flavidifolia\", \"Rosa flexibilis\", \"Rosa flexuosa\", \"Rosa fraxinoides\", \"Rosa frivaldskyi\", \"Rosa frivaldszkyi\", \"Rosa frondosa\", \"Rosa gabrielis\", \"Rosa generalis\", \"Rosa glaberrima\", \"Rosa glauca\", \"Rosa glaucescens\", \"Rosa glaucina\", \"Rosa globularis\", \"Rosa heterostyla\", \"Rosa hirsuta\", \"Rosa hirtella\", \"Rosa horridula\", \"Rosa inconspicua\", \"Rosa intercedens\", \"Rosa istriaca\", \"Rosa istrica\", \"Rosa keissleriana\", \"Rosa laxifolia\", \"Rosa laxiphylla\", \"Rosa lemaitrei\", \"Rosa lioclada\", \"Rosa litigiosa\", \"Rosa litvinovii var. slobodjanii\", \"Rosa lonaczevskii\", \"Rosa longituba\", \"Rosa ludibunda\", \"Rosa lutetiana\", \"Rosa lutetiana var. glaucescens\", \"Rosa lutetiana var. globularis\", \"Rosa lutetiana var. nitens\", \"Rosa lutetiana var. senticosa\", \"Rosa macrantha\", \"Rosa macroacantha\", \"Rosa macrocarpa\", \"Rosa macrostylis\", \"Rosa maeotica\", \"Rosa maialis\", \"Rosa mallardiana\", \"Rosa mandonii\", \"Rosa marisensis\", \"Rosa mediata\", \"Rosa medioxima\", \"Rosa mexicana\", \"Rosa mollardiana\", \"Rosa montivaga\", \"Rosa mucronulata\", \"Rosa mygindii\", \"Rosa myrtilloides\", \"Rosa nemophila\", \"Rosa nervulosa\", \"Rosa nitens\", \"Rosa novella\", \"Rosa oblongata\", \"Rosa occulta\", \"Rosa ochroleuca var. glaberrima\", \"Rosa ololeia\", \"Rosa opaca\", \"Rosa oreades\", \"Rosa oxyphylla\", \"Rosa penchenati\", \"Rosa penchinatii\", \"Rosa podolica\", \"Rosa polyodon\", \"Rosa porrectidens\", \"Rosa praeterita\", \"Rosa pratincola\", \"Rosa prutensis\", \"Rosa pseudoblondeana\", \"Rosa psilophylla\", \"Rosa pubens\", \"Rosa ramosissima\", \"Rosa raui\", \"Rosa reboudiana\", \"Rosa retusa\", \"Rosa reuteri myriodonta\", \"Rosa rorida\", \"Rosa rougeonensis\", \"Rosa rubelliflora\", \"Rosa rubescens\", \"Rosa sarmentacea\", \"Rosa sarmentosa\", \"Rosa saxatilis\", \"Rosa sazillacensis\", \"Rosa sazilliacensis\", \"Rosa semibiserrata\", \"Rosa semiglandulosa\", \"Rosa senticosa\", \"Rosa separabilis\", \"Rosa sepium\", \"Rosa seposita\", \"Rosa simplicidens\", \"Rosa slobodjanii\", \"Rosa sosnovskyi\", \"Rosa sphaerica\", \"Rosa sphaeroides\", \"Rosa spherica\", \"Rosa spuria\", \"Rosa spuria var. szliacsensis\", \"Rosa stenocarpa\", \"Rosa stipularis\", \"Rosa subcanina\", \"Rosa subertii\", \"Rosa superba\", \"Rosa sylvestris\", \"Rosa sylvularum\", \"Rosa syntrichostyla\", \"Rosa systylomorpha\", \"Rosa timbaliana\", \"Rosa tomentella subsp. blondeauana\", \"Rosa tourangianiana\", \"Rosa touranginiana\", \"Rosa transsilvanica\", \"Rosa trichoneura\", \"Rosa tyraica\", \"Rosa venosa\", \"Rosa veredicata\", \"Rosa verlotii\", \"Rosa villosiucula\", \"Rosa vinacea\", \"Rosa vinealis\", \"Rosa vinetorum\", \"Rosa viridicata\", \"Rosa wettsteinii\", \"Rosa \\u00d7andegavensis var. condensata\", \"Rosa \\u00d7dumalis var. fraxinoides\", \"Rosa \\u00d7dumetorum subsp. dumetorum\", \"Rosa \\u00d7spinulifolia var. glabrata\", \"Rosa \\u00d7urbica var. trichoneura\", \"Rosablondeauana\", \"Rosasurculosa\"], \"image\": {\"value\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/knowledge_base/wikidata/637/637ed2381b1e9f3a051f15915121340e4c14ab6d.jpg\", \"citation\": \"//commons.wikimedia.org/wiki/User:Roberta_F.\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"edible_parts\": [\"fruit\", \"flowers\", \"seeds\"], \"watering\": {\"max\": 2, \"min\": 2}, \"propagation_methods\": null, \"best_light_condition\": \"This plant thrives in full sun but can tolerate partial shade. Ideally, it should receive at least six hours of direct sunlight each day. In areas with very hot summers, some afternoon shade can help prevent the leaves from scorching. Adequate light is essential for healthy growth and abundant flowering.\", \"best_soil_type\": \"The plant prefers well-draining soil that is rich in organic matter. A loamy soil with a slightly acidic to neutral pH is ideal. Good drainage is crucial to prevent waterlogging, which can lead to root diseases. Adding compost or well-rotted manure can improve soil fertility and structure.\", \"common_uses\": \"The plant is commonly used for its ornamental value in gardens and landscapes. Its bright, colorful flowers and attractive foliage make it a popular choice. Additionally, the fruit, known as rose hips, is rich in vitamin C and is used in teas, jams, and herbal supplements. The plant is also used in natural hedging and erosion control due to its dense growth habit.\", \"cultural_significance\": \"Historically, this plant has been valued for its medicinal properties and has been used in traditional remedies. It is often associated with love and beauty in various cultures. In some regions, it is also a symbol of resilience and endurance due to its hardy nature and ability to thrive in challenging conditions.\", \"toxicity\": \"This plant is generally considered non-toxic to humans and animals. However, the sharp thorns can cause physical injury if not handled carefully. It's always a good idea to wear gloves when pruning or handling the plant to avoid scratches and punctures.\", \"best_watering\": \"Watering should be done regularly but not excessively. The soil should be kept moist, especially during the growing season. It's important to let the top inch of soil dry out between waterings to prevent root rot. Overwatering can be just as harmful as underwatering, so finding a balance is key. During the winter months, reduce the frequency of watering as the plant's growth slows down.\", \"language\": \"en\", \"entity_id\": \"ee0c4aa9159524fc\"}}, {\"id\": \"56da7aaa45e2e77e\", \"name\": \"Rosa abietina\", \"probability\": 0.0198, \"similar_images\": [{\"id\": \"c1b9e62286b3f926ceaf53eb32ecbee992d1fad6\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/c1b/9e62286b3f926ceaf53eb32ecbee992d1fad6.jpeg\", \"license_name\": \"CC BY-SA 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/4.0/\", \"citation\": \"Annemarie Ahrens-Stehle\", \"similarity\": 0.84, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/c1b/9e62286b3f926ceaf53eb32ecbee992d1fad6.small.jpeg\"}, {\"id\": \"313f1db552615d0a57c1d25c2ec248fcdf9faa61\", \"url\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/313/f1db552615d0a57c1d25c2ec248fcdf9faa61.jpeg\", \"license_name\": \"CC BY-SA 4.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/4.0/\", \"citation\": \"Monteiro Henrique\", \"similarity\": 0.772, \"url_small\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/similar_images/4/313/f1db552615d0a57c1d25c2ec248fcdf9faa61.small.jpeg\"}], \"details\": {\"common_names\": [\"Pine Rose\"], \"taxonomy\": {\"class\": \"Magnoliopsida\", \"genus\": \"Rosa\", \"order\": \"Rosales\", \"family\": \"Rosaceae\", \"phylum\": \"Tracheophyta\", \"kingdom\": \"Plantae\"}, \"url\": \"https://en.wikipedia.org/wiki/Rosa_abietina\", \"gbif_id\": 7914926, \"inaturalist_id\": 487634, \"rank\": \"species\", \"description\": {\"value\": \"Rosa abietina is a species of rose that was described by Jean Charles Marie Grenier. Rosa abietina is part of the genus Rosa, and the family Rosaceae.\", \"citation\": \"https://en.wikipedia.org/wiki/Rosa_abietina\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"synonyms\": [\"Rosa abietina\", \"Rosa abietina pycnocephala\", \"Rosa abietina pyrenocephala\", \"Rosa abietina var. sancti-martinii\", \"Rosa abietina var. stmartinii\", \"Rosa abietina var. thomasii\", \"Rosa canina var. abietina\", \"Rosa communis subsp. abietina\", \"Rosa dematranea\", \"Rosa favratii\", \"Rosa gisleri\", \"Rosa glauca subsp. abietina\", \"Rosa guentheri\", \"Rosa obtusifolia subsp. abietina\", \"Rosa thomasiae\", \"Rosa thomasii\", \"Rosa tomentella thomasii\", \"Rosa tomentella var. abietina\"], \"image\": {\"value\": \"https://plant-id.ams3.cdn.digitaloceanspaces.com/knowledge_base/wikidata/a2e/a2e50db3e546224552e430fd73906104327e93ef.jpg\", \"citation\": \"//commons.wikimedia.org/wiki/User:Meneerke_bloem\", \"license_name\": \"CC BY-SA 3.0\", \"license_url\": \"https://creativecommons.org/licenses/by-sa/3.0/\"}, \"edible_parts\": null, \"watering\": null, \"propagation_methods\": null, \"best_light_condition\": \"This plant thrives in full sun to partial shade. It needs at least six hours of direct sunlight each day for optimal growth. If grown indoors, placing it near a south-facing window is ideal. However, it can tolerate some shade, especially in hotter climates where too much direct sunlight can cause stress.\", \"best_soil_type\": \"The ideal soil for this plant is well-draining and rich in organic matter. A loamy soil with a slightly acidic to neutral pH is best. Adding compost or well-rotted manure can improve soil fertility and structure. Avoid heavy clay soils that retain too much water, as this can lead to root rot.\", \"common_uses\": \"Common uses for this plant include ornamental purposes in gardens and landscapes. It is also used in floral arrangements and bouquets due to its attractive appearance. Additionally, some parts of the plant are used in traditional medicine, although caution is advised due to its toxicity.\", \"cultural_significance\": \"This plant holds cultural significance in various regions. It is often associated with love and beauty in many cultures. In some traditions, it is used in ceremonies and celebrations. Its presence in gardens and public spaces often symbolizes peace and tranquility.\", \"toxicity\": \"This plant is toxic to both humans and animals. Ingesting any part of the plant can cause symptoms such as nausea, vomiting, and diarrhea. Pets, especially cats and dogs, should be kept away from it to prevent accidental poisoning. Always wear gloves when handling the plant to avoid skin irritation.\", \"best_watering\": \"Watering should be done consistently but not excessively. The soil should be kept moist but not waterlogged. It's best to water in the morning so the plant has time to absorb moisture before the heat of the day. During the growing season, regular watering is crucial, but in the winter, the frequency can be reduced. Always check the top inch of soil; if it feels dry, it's time to water.\", \"language\": \"en\", \"entity_id\": \"56da7aaa45e2e77e\"}}]}, \"is_plant\": {\"probability\": 0.8551224, \"threshold\": 0.5, \"binary\": true}}, \"status\": \"COMPLETED\", \"sla_compliant_client\": true, \"sla_compliant_system\": true, \"created\": 1741228394.838601, \"completed\": 1741228395.161023}"
                val plantResponse = parsePlantResponse(apiResponse)
                displayPlantResponse(plantResponse, currentSuggestionIndex)

                findViewById<TextView>(R.id.noButton).setOnClickListener {
                    currentSuggestionIndex++
                    lifecycleScope.launch {
                        displayPlantResponse(plantResponse, currentSuggestionIndex)
                    }
                }

                findViewById<TextView>(R.id.yesButton).setOnClickListener {
                    lifecycleScope.launch {

                        val plantBookResponse = withContext(Dispatchers.IO) {
                            callPlantBookAPIwithAPIkey(plantResponse.result.classification.suggestions[currentSuggestionIndex % plantResponse.result.classification.suggestions.size].name)
                        }
                        Log.d("plantbookrepsonse", plantBookResponse.toString())

                        ndviData = withContext(Dispatchers.Default) {// TODO this is taking a loooong time, find a fix
                            processImage(imageUri)
                        }
                        Log.d("ndvi", ndviData.toString())
                    }
                    registerPlantInFirebase(
                    userId, nickname, IotId, type, imageUrl, ndviData,
                    imageHistory = "",
                    healthHistory = "",
                    plantIdResponse = plantResponse,
                    suggestionIndex =    currentSuggestionIndex,
                    plantBookData = null,
                    context = this@AssessPlantActivity
                )

//                    val intent = Intent(this@AssessPlantActivity, HomePageActivity::class.java)
//                startActivity(intent)
                }

            } catch (e: Exception) {
                Log.e("AnalyzeImage", "Error analyzing image: ${e.message}", e)
                Toast.makeText(
                    this@AssessPlantActivity,
                    "Failed to analyze image: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun processImage(uri: Uri): String {
        var healthIndex: String? = null
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)
            val finalPixelData = extractPixelData(contrastedBitmap)
            val averageVARI = calculateVARI(finalPixelData)

            healthIndex = JSONObject().apply {
                put("averageVARI", averageVARI)
            }.toString()

            Log.d("VARI_DEBUG", "Calculated VARI: $healthIndex")
        }
        return healthIndex!!
    }

    private fun registerPlantInFirebase(
        userId: String,
        nickname: String,
        IotId: String,
        type: String,
        imageUrl: String,
        ndviData: String?,
        imageHistory: String?,
        healthHistory: String?,
        plantIdResponse: PlantResponse,
        suggestionIndex: Int,
        plantBookData: String?,
        context: Context
    ) {
        val database = FirebaseDatabase.getInstance().reference
        val plantRef = database.child("users").child(userId).child("plants").child(nickname)

        val updates = mutableMapOf<String, Any>(
            "favorite" to "no",
            "IotId" to IotId,
            "type" to type,
            "image" to imageUrl,
            "healthIndex" to (ndviData ?: ""),
//            "plantId" to (plantIdData ?: ""),
            "plantBook" to (plantBookData ?: "")
        )

        plantIdResponse.let { response ->
            val classification = response.result.classification
            val suggestions = classification.suggestions

            if (suggestions.isNotEmpty()) {
                val suggestion = suggestions[suggestionIndex % plantIdResponse.result.classification.suggestions.size] // Assuming you want to save the first suggestion

                updates["plantName"] = suggestion.name
                updates["probability"] = suggestion.probability

                val similarImages = suggestion.similar_images.map { it.url }
                updates["similarImages"] = similarImages

                val details = suggestion.details
                updates["commonNames"] = details.common_names
                updates["description"] = details.description.value
            }
        }

        val timestamp = System.currentTimeMillis()
        imageHistory?.let { history ->
            updates["imageHistory/$timestamp"] = history
        }
        healthHistory?.let { history ->
            updates["healthIndexHistory/$timestamp"] = history
        }
        plantRef.setValue(updates)
            .addOnSuccessListener {
                Toast.makeText(
                    context,
                    "Plant image and history updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    context,
                    "Failed to update plant data: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun parsePlantResponse(jsonString: String): PlantResponse {
        val gson = Gson()
        return gson.fromJson(jsonString, PlantResponse::class.java)
    }

    private suspend fun displayPlantResponse(plantResponse: PlantResponse, i: Int) {
            val Suggestion = plantResponse.result.classification.suggestions[i % plantResponse.result.classification.suggestions.size]

            val plantName = Suggestion.name
            val probability = Suggestion.probability
            val similarImages = Suggestion.similar_images.map { it.url }
            Log.d("Similar images", similarImages.toString())
            val description = Suggestion.details.description.value
            val common_names = Suggestion.details.common_names.joinToString(", ")

            withContext(Dispatchers.Main) {

                plantNames.text = "Plant Name: $plantName\n\nCommon Names: $common_names"
                identificationResults.text =
                    "Probability: $probability\n\nDescription: $description"
                initialiseHorizontalScrollView(similarImages)
            }
        }

}

//TODO add loading screen, create data class for plantbook api response, store only necessary data in firebase
