package com.dynox.eutrip.domain

import org.json.JSONArray
import org.json.JSONObject

object EuTripCatalogParser {
    fun parse(rawJson: String): EuTripCatalog {
        val root = JSONObject(rawJson)
        val fxObj = root.getJSONObject("fxToPln")
        val fxMap = buildMap<String, Double> {
            val keys = fxObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, fxObj.getDouble(key))
            }
        }

        val countriesArr = root.getJSONArray("countries")
        val countries = buildList {
            for (i in 0 until countriesArr.length()) {
                add(parseCountry(countriesArr.getJSONObject(i)))
            }
        }

        val speedFinesArr = root.getJSONArray("polishSpeedFines")
        val speedFines = buildList {
            for (i in 0 until speedFinesArr.length()) {
                val o = speedFinesArr.getJSONObject(i)
                add(
                    SpeedFineBracket(
                        id = o.getString("id"),
                        label = o.getString("label"),
                        minOver = o.getInt("minOver"),
                        maxOver = o.getInt("maxOver"),
                        finePln = o.getInt("finePln"),
                        recidivismPln = if (o.isNull("recidivismPln")) null else o.getInt("recidivismPln"),
                        points = o.getInt("points"),
                        licenseLossRisk = o.getBoolean("licenseLossRisk"),
                    ),
                )
            }
        }

        val offensesArr = root.getJSONArray("polishCommonOffenses")
        val offenses = buildList {
            for (i in 0 until offensesArr.length()) {
                val o = offensesArr.getJSONObject(i)
                add(
                    CommonOffense(
                        titlePl = o.getString("titlePl"),
                        titleEn = o.getString("titleEn"),
                        titleDe = o.getString("titleDe"),
                        fine = o.getString("fine"),
                        points = o.getInt("points"),
                    ),
                )
            }
        }

        return EuTripCatalog(
            catalogVersion = root.getString("catalogVersion"),
            lastVerifiedDate = root.getString("lastVerifiedDate"),
            fxReferenceDate = root.getString("fxReferenceDate"),
            yourEuropeUrl = root.getString("yourEuropeUrl"),
            polishPointsUrl = root.getString("polishPointsUrl"),
            fxToPln = fxMap,
            countries = countries,
            polishSpeedFines = speedFines,
            polishCommonOffenses = offenses,
        )
    }

    private fun parseCountry(o: JSONObject): CountryRule {
        val vigObj = o.getJSONObject("vignette")
        val tiersArr = vigObj.getJSONArray("tiers")
        val tiers = buildList {
            for (i in 0 until tiersArr.length()) {
                val t = tiersArr.getJSONObject(i)
                add(
                    VignetteTier(
                        duration = VignetteDuration.valueOf(t.getString("duration")),
                        labelPl = t.getString("labelPl"),
                        labelEn = t.getString("labelEn"),
                        labelDe = t.getString("labelDe"),
                        price = t.getDouble("price"),
                    ),
                )
            }
        }
        return CountryRule(
            code = o.getString("code"),
            flag = o.getString("flag"),
            namePl = o.getString("namePl"),
            nameEn = o.getString("nameEn"),
            nameDe = o.getString("nameDe"),
            emergencyNote = o.getString("emergencyNote"),
            speedCar = parseSpeed(o.getJSONObject("speedCar")),
            speedTrailer = parseSpeed(o.getJSONObject("speedTrailer")),
            bacGeneral = o.getDouble("bacGeneral"),
            bacNovice = o.getDouble("bacNovice"),
            drlPl = o.getString("drlPl"),
            drlEn = o.getString("drlEn"),
            drlDe = o.getString("drlDe"),
            equipmentPl = parseStringList(o.getJSONArray("equipmentPl")),
            equipmentEn = parseStringList(o.getJSONArray("equipmentEn")),
            equipmentDe = parseStringList(o.getJSONArray("equipmentDe")),
            winterTiresPl = o.getString("winterTiresPl"),
            winterTiresEn = o.getString("winterTiresEn"),
            winterTiresDe = o.getString("winterTiresDe"),
            ecoZonePl = o.getString("ecoZonePl"),
            ecoZoneEn = o.getString("ecoZoneEn"),
            ecoZoneDe = o.getString("ecoZoneDe"),
            tipPl = o.getString("tipPl"),
            tipEn = o.getString("tipEn"),
            tipDe = o.getString("tipDe"),
            rulesSourceUrl = o.getString("rulesSourceUrl"),
            vignette = VignetteInfo(
                tollType = TollType.valueOf(vigObj.getString("tollType")),
                portalName = vigObj.getString("portalName"),
                officialUrl = vigObj.getString("officialUrl"),
                currency = vigObj.getString("currency"),
                notePl = vigObj.getString("notePl"),
                noteEn = vigObj.getString("noteEn"),
                noteDe = vigObj.getString("noteDe"),
                tiers = tiers,
                trailerSecondVignette = vigObj.getBoolean("trailerSecondVignette"),
            ),
        )
    }

    private fun parseSpeed(o: JSONObject): SpeedLimits = SpeedLimits(
        urban = o.getInt("urban"),
        rural = o.getInt("rural"),
        express = o.getInt("express"),
        motorway = o.getInt("motorway"),
    )

    private fun parseStringList(arr: JSONArray): List<String> = buildList {
        for (i in 0 until arr.length()) {
            add(arr.getString(i))
        }
    }
}
