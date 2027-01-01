package com.example.data.model

object PresetCatalog {

    val builtInPresets: List<DuskPreset> = listOf(
        DuskPreset(
            id = "portra_400",
            name = "PORTRA 400",
            description = "Balanced warm skin tones, gentle highlight roll-off, fine organic grain.",
            category = PresetCategory.FILM,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.15f,
                contrast = -0.06f,
                highlights = -0.22f,
                shadows = 0.24f,
                whites = 0.08f,
                blacks = 0.10f,
                saturation = -0.06f,
                vibrance = 0.12f,
                temperature = 0.16f,
                tint = 0.05f,
                grain = 0.22f,
                fade = 0.08f,
                shadowsWheel = ColorWheelValue(hue = 38f, saturation = 0.08f),
                highlightsWheel = ColorWheelValue(hue = 42f, saturation = 0.12f),
                rgbCurve = listOf(
                    CurvePoint(0f, 0.04f),
                    CurvePoint(0.25f, 0.26f),
                    CurvePoint(0.55f, 0.56f),
                    CurvePoint(0.82f, 0.81f),
                    CurvePoint(1f, 0.96f)
                )
            )
        ),
        DuskPreset(
            id = "portra_soft",
            name = "PORTRA SOFT",
            description = "Airy pastel contrast with luminous shadows and delicate halation.",
            category = PresetCategory.PORTRAIT,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.28f,
                contrast = -0.14f,
                highlights = -0.30f,
                shadows = 0.34f,
                saturation = -0.14f,
                vibrance = 0.08f,
                temperature = 0.12f,
                tint = 0.08f,
                fade = 0.14f,
                softness = 0.18f,
                grain = 0.14f,
                halation = 0.12f,
                highlightsWheel = ColorWheelValue(hue = 35f, saturation = 0.10f)
            )
        ),
        DuskPreset(
            id = "golden_dusk",
            name = "GOLDEN DUSK",
            description = "Amber horizon glow with rich sculpted shadows and warm sand highlights.",
            category = PresetCategory.WARM,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.08f,
                contrast = 0.12f,
                highlights = -0.18f,
                shadows = 0.14f,
                temperature = 0.34f,
                tint = 0.10f,
                saturation = 0.08f,
                vibrance = 0.18f,
                bloom = 0.22f,
                halation = 0.18f,
                vignette = 0.22f,
                grain = 0.18f,
                shadowsWheel = ColorWheelValue(hue = 220f, saturation = 0.12f),
                highlightsWheel = ColorWheelValue(hue = 36f, saturation = 0.28f)
            )
        ),
        DuskPreset(
            id = "fuji_nostalgia",
            name = "FUJI NOSTALGIA",
            description = "Emerald shadow undertone paired with warm amber midtones and muted reds.",
            category = PresetCategory.FILM,
            isPro = true,
            sampleType = 0,
            config = EditConfig(
                contrast = 0.10f,
                highlights = -0.20f,
                shadows = 0.18f,
                temperature = 0.14f,
                tint = -0.12f,
                saturation = -0.08f,
                vibrance = 0.14f,
                grain = 0.28f,
                fade = 0.12f,
                shadowsWheel = ColorWheelValue(hue = 158f, saturation = 0.18f),
                midtonesWheel = ColorWheelValue(hue = 44f, saturation = 0.09f),
                highlightsWheel = ColorWheelValue(hue = 48f, saturation = 0.16f)
            )
        ),
        DuskPreset(
            id = "cinema_teal",
            name = "CINEMA TEAL",
            description = "Anamorphic twilight balance: cool cyan shadows and warm tungsten highlights.",
            category = PresetCategory.CINEMATIC,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                contrast = 0.22f,
                highlights = -0.16f,
                shadows = -0.08f,
                temperature = -0.08f,
                saturation = -0.04f,
                vibrance = 0.16f,
                clarity = 0.16f,
                vignette = 0.30f,
                halation = 0.16f,
                grain = 0.20f,
                shadowsWheel = ColorWheelValue(hue = 196f, saturation = 0.34f),
                highlightsWheel = ColorWheelValue(hue = 34f, saturation = 0.26f)
            )
        ),
        DuskPreset(
            id = "cinema_warm",
            name = "CINEMA WARM",
            description = "Rich tungsten theatrical grade with creamy blacks and amber specular bloom.",
            category = PresetCategory.CINEMATIC,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.06f,
                contrast = 0.18f,
                highlights = -0.22f,
                shadows = 0.12f,
                temperature = 0.28f,
                tint = 0.06f,
                saturation = 0.04f,
                bloom = 0.26f,
                halation = 0.24f,
                vignette = 0.32f,
                grain = 0.26f,
                shadowsWheel = ColorWheelValue(hue = 28f, saturation = 0.16f),
                highlightsWheel = ColorWheelValue(hue = 42f, saturation = 0.24f)
            )
        ),
        DuskPreset(
            id = "midnight_blue",
            name = "MIDNIGHT BLUE",
            description = "Quiet blue-hour atmosphere with crisp indigo shadows and silver highlights.",
            category = PresetCategory.COOL,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.18f,
                contrast = 0.16f,
                highlights = -0.14f,
                shadows = 0.10f,
                temperature = -0.34f,
                tint = 0.06f,
                saturation = -0.12f,
                clarity = 0.14f,
                vignette = 0.28f,
                grain = 0.22f,
                shadowsWheel = ColorWheelValue(hue = 218f, saturation = 0.28f),
                highlightsWheel = ColorWheelValue(hue = 210f, saturation = 0.08f)
            )
        ),
        DuskPreset(
            id = "noir_classic",
            name = "NOIR CLASSIC",
            description = "High-contrast silver gelatin monochrome with deep charcoal blacks.",
            category = PresetCategory.MONOCHROME,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                exposure = 0.04f,
                contrast = 0.38f,
                highlights = 0.12f,
                shadows = -0.24f,
                whites = 0.18f,
                blacks = -0.22f,
                saturation = -1.0f,
                clarity = 0.28f,
                grain = 0.34f,
                vignette = 0.36f,
                rgbCurve = listOf(
                    CurvePoint(0f, 0.02f),
                    CurvePoint(0.24f, 0.16f),
                    CurvePoint(0.50f, 0.50f),
                    CurvePoint(0.76f, 0.84f),
                    CurvePoint(1f, 0.98f)
                )
            )
        ),
        DuskPreset(
            id = "soft_vintage",
            name = "SOFT VINTAGE",
            description = "Sun-washed matte film tones with lifted charcoal blacks and mellow warmth.",
            category = PresetCategory.VINTAGE,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                contrast = -0.12f,
                highlights = -0.24f,
                shadows = 0.28f,
                temperature = 0.18f,
                tint = 0.04f,
                saturation = -0.22f,
                fade = 0.24f,
                grain = 0.26f,
                vignette = 0.18f,
                shadowsWheel = ColorWheelValue(hue = 46f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "urban_film",
            name = "URBAN FILM",
            description = "Gritty street stock with sculpted concrete midtones and muted primaries.",
            category = PresetCategory.STREET,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                contrast = 0.24f,
                highlights = -0.26f,
                shadows = 0.16f,
                temperature = -0.06f,
                tint = -0.08f,
                saturation = -0.18f,
                clarity = 0.26f,
                texture = 0.22f,
                grain = 0.38f,
                vignette = 0.24f,
                shadowsWheel = ColorWheelValue(hue = 185f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "desert_light",
            name = "DESERT LIGHT",
            description = "Dry ochre warmth with crisp canyon contrast and terracotta shadows.",
            category = PresetCategory.LANDSCAPE,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.10f,
                contrast = 0.14f,
                highlights = -0.20f,
                shadows = 0.16f,
                temperature = 0.38f,
                tint = 0.08f,
                saturation = -0.06f,
                vibrance = 0.22f,
                dehaze = 0.16f,
                clarity = 0.12f,
                grain = 0.14f,
                highlightsWheel = ColorWheelValue(hue = 38f, saturation = 0.20f)
            )
        ),
        DuskPreset(
            id = "nordic_clean",
            name = "NORDIC CLEAN",
            description = "Restrained Scandinavian clarity with cool linen whites and quiet neutrals.",
            category = PresetCategory.MINIMAL,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.12f,
                contrast = 0.06f,
                highlights = -0.12f,
                shadows = 0.18f,
                temperature = -0.14f,
                tint = -0.02f,
                saturation = -0.24f,
                clarity = 0.10f,
                sharpness = 0.18f,
                fade = 0.04f
            )
        ),
        DuskPreset(
            id = "analog_fade",
            name = "ANALOG FADE",
            description = "Expired 35mm emulsion with raised matte floor and gentle cyan drift.",
            category = PresetCategory.VINTAGE,
            isPro = true,
            sampleType = 1,
            config = EditConfig(
                contrast = -0.16f,
                highlights = -0.28f,
                shadows = 0.32f,
                saturation = -0.26f,
                temperature = 0.10f,
                fade = 0.32f,
                grain = 0.42f,
                chromaticAberration = 0.18f,
                shadowsWheel = ColorWheelValue(hue = 165f, saturation = 0.14f),
                highlightsWheel = ColorWheelValue(hue = 44f, saturation = 0.18f)
            )
        ),
        DuskPreset(
            id = "silver_grain",
            name = "SILVER GRAIN",
            description = "Tonal fine-art monochrome with supple midtone separation and rich grain.",
            category = PresetCategory.MONOCHROME,
            isPro = true,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.06f,
                contrast = 0.18f,
                highlights = -0.12f,
                shadows = 0.22f,
                saturation = -1.0f,
                fade = 0.14f,
                grain = 0.46f,
                clarity = 0.14f,
                vignette = 0.18f
            )
        ),
        DuskPreset(
            id = "moody_portrait",
            name = "MOODY PORTRAIT",
            description = "Intimate chiaroscuro lighting with sculpted shadow depth and amber skin.",
            category = PresetCategory.PORTRAIT,
            isPro = true,
            sampleType = 1,
            config = EditConfig(
                exposure = -0.16f,
                contrast = 0.24f,
                highlights = -0.24f,
                shadows = -0.12f,
                temperature = 0.16f,
                saturation = -0.16f,
                vibrance = 0.10f,
                clarity = 0.14f,
                vignette = 0.38f,
                grain = 0.20f,
                shadowsWheel = ColorWheelValue(hue = 212f, saturation = 0.14f),
                highlightsWheel = ColorWheelValue(hue = 36f, saturation = 0.18f)
            )
        ),
        DuskPreset(
            id = "faded_memories",
            name = "FADED MEMORIES",
            description = "Soft twilight haze evoking archival print albums with muted golden tones.",
            category = PresetCategory.MINIMAL,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                contrast = -0.18f,
                highlights = -0.32f,
                shadows = 0.36f,
                temperature = 0.22f,
                saturation = -0.30f,
                fade = 0.28f,
                softness = 0.24f,
                bloom = 0.18f,
                grain = 0.22f
            )
        ),
        DuskPreset(
            id = "solar_amber",
            name = "SOLAR AMBER",
            description = "Sun-drenched honeyed highlights with lifted bronze shadows and soft halation.",
            category = PresetCategory.WARM,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.14f,
                contrast = 0.08f,
                highlights = -0.16f,
                shadows = 0.20f,
                temperature = 0.44f,
                tint = 0.12f,
                vibrance = 0.24f,
                bloom = 0.30f,
                halation = 0.26f,
                grain = 0.16f,
                highlightsWheel = ColorWheelValue(hue = 34f, saturation = 0.30f),
                shadowsWheel = ColorWheelValue(hue = 28f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "ektachrome_64",
            name = "VELVET SLIDE 64",
            description = "Crisp slide-film saturation with deep emerald blues and punchy highlight clarity.",
            category = PresetCategory.FILM,
            isPro = true,
            sampleType = 0,
            config = EditConfig(
                exposure = -0.08f,
                contrast = 0.28f,
                highlights = -0.10f,
                shadows = -0.16f,
                temperature = -0.10f,
                tint = 0.04f,
                saturation = 0.16f,
                vibrance = 0.20f,
                clarity = 0.20f,
                dehaze = 0.14f,
                grain = 0.12f,
                shadowsWheel = ColorWheelValue(hue = 210f, saturation = 0.20f),
                highlightsWheel = ColorWheelValue(hue = 46f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "tokyo_rain",
            name = "TOKYO RAIN",
            description = "Wet asphalt twilight with slate-cyan midtones and luminous warm storefront glow.",
            category = PresetCategory.STREET,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.14f,
                contrast = 0.24f,
                highlights = -0.18f,
                shadows = 0.06f,
                temperature = -0.22f,
                tint = 0.10f,
                saturation = -0.04f,
                vibrance = 0.18f,
                clarity = 0.22f,
                halation = 0.30f,
                bloom = 0.22f,
                vignette = 0.34f,
                grain = 0.26f,
                shadowsWheel = ColorWheelValue(hue = 192f, saturation = 0.32f),
                highlightsWheel = ColorWheelValue(hue = 30f, saturation = 0.24f)
            )
        ),
        DuskPreset(
            id = "velvet_rose",
            name = "VELVET ROSE",
            description = "Muted blush warmth with soft window-light skin tones and creamy shadow fade.",
            category = PresetCategory.PORTRAIT,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.16f,
                contrast = -0.10f,
                highlights = -0.24f,
                shadows = 0.26f,
                temperature = 0.10f,
                tint = 0.22f,
                saturation = -0.12f,
                softness = 0.16f,
                fade = 0.12f,
                bloom = 0.14f,
                grain = 0.15f,
                highlightsWheel = ColorWheelValue(hue = 12f, saturation = 0.16f),
                shadowsWheel = ColorWheelValue(hue = 340f, saturation = 0.10f)
            )
        ),
        DuskPreset(
            id = "slate_harbor",
            name = "SLATE HARBOR",
            description = "Overcast maritime blues with crisp stone neutrals and restrained silver highlights.",
            category = PresetCategory.COOL,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = -0.06f,
                contrast = 0.14f,
                highlights = -0.20f,
                shadows = 0.12f,
                temperature = -0.28f,
                tint = -0.06f,
                saturation = -0.28f,
                clarity = 0.18f,
                dehaze = 0.16f,
                grain = 0.18f,
                shadowsWheel = ColorWheelValue(hue = 208f, saturation = 0.22f)
            )
        ),
        DuskPreset(
            id = "obsidian_bw",
            name = "OBSIDIAN BW",
            description = "Ultra-deep architectural monochrome with glistening specular whites and sharp texture.",
            category = PresetCategory.MONOCHROME,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.12f,
                contrast = 0.46f,
                highlights = 0.18f,
                shadows = -0.32f,
                whites = 0.22f,
                blacks = -0.28f,
                saturation = -1.0f,
                clarity = 0.36f,
                texture = 0.24f,
                sharpness = 0.24f,
                vignette = 0.42f,
                grain = 0.28f
            )
        ),
        DuskPreset(
            id = "pine_forest",
            name = "PINE FOREST",
            description = "Moody Pacific Northwest canopy tones with earthy olives and softened highlights.",
            category = PresetCategory.LANDSCAPE,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = -0.10f,
                contrast = 0.14f,
                highlights = -0.26f,
                shadows = 0.14f,
                temperature = -0.04f,
                tint = -0.14f,
                saturation = -0.16f,
                vibrance = 0.14f,
                clarity = 0.16f,
                vignette = 0.22f,
                grain = 0.20f,
                shadowsWheel = ColorWheelValue(hue = 148f, saturation = 0.20f),
                highlightsWheel = ColorWheelValue(hue = 52f, saturation = 0.12f)
            )
        ),
        DuskPreset(
            id = "sunlit_linen",
            name = "SUNLIT LINEN",
            description = "Quiet editorial brightness crafted for neutral interiors, travel, and minimalism.",
            category = PresetCategory.MINIMAL,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.24f,
                contrast = -0.06f,
                highlights = -0.18f,
                shadows = 0.24f,
                temperature = 0.12f,
                saturation = -0.20f,
                fade = 0.08f,
                softness = 0.08f,
                sharpness = 0.12f,
                grain = 0.10f
            )
        ),
        DuskPreset(
            id = "amber_tungsten",
            name = "AMBER TUNGSTEN",
            description = "Late-night diner cinema look with rich amber halation and velvet shadow roll-off.",
            category = PresetCategory.CINEMATIC,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.08f,
                contrast = 0.20f,
                highlights = -0.14f,
                shadows = 0.10f,
                temperature = 0.36f,
                tint = 0.14f,
                saturation = 0.06f,
                bloom = 0.32f,
                halation = 0.34f,
                vignette = 0.36f,
                grain = 0.30f,
                shadowsWheel = ColorWheelValue(hue = 24f, saturation = 0.18f),
                highlightsWheel = ColorWheelValue(hue = 38f, saturation = 0.30f)
            )
        ),
        DuskPreset(
            id = "coastal_mist",
            name = "COASTAL MIST",
            description = "Weightless seaside haze with pale aqua undertones and lifted pearl blacks.",
            category = PresetCategory.LANDSCAPE,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.20f,
                contrast = -0.16f,
                highlights = -0.22f,
                shadows = 0.28f,
                temperature = -0.18f,
                tint = -0.04f,
                saturation = -0.26f,
                dehaze = -0.14f,
                fade = 0.20f,
                softness = 0.18f,
                grain = 0.12f,
                shadowsWheel = ColorWheelValue(hue = 190f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "sepia_archive",
            name = "SEPIA ARCHIVE",
            description = "Warm museum darkroom toning reminiscent of century-old albumen paper prints.",
            category = PresetCategory.VINTAGE,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                contrast = 0.12f,
                highlights = -0.18f,
                shadows = 0.22f,
                saturation = -0.78f,
                temperature = 0.38f,
                tint = 0.08f,
                fade = 0.22f,
                vignette = 0.30f,
                grain = 0.34f,
                midtonesWheel = ColorWheelValue(hue = 36f, saturation = 0.26f)
            )
        ),
        DuskPreset(
            id = "chrome_street",
            name = "CHROME STREET",
            description = "High-microcontrast documentary grade with punchy shadows and clean steel tones.",
            category = PresetCategory.STREET,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = 0.02f,
                contrast = 0.30f,
                highlights = -0.22f,
                shadows = 0.10f,
                temperature = -0.08f,
                saturation = -0.14f,
                clarity = 0.32f,
                texture = 0.26f,
                sharpness = 0.22f,
                grain = 0.24f,
                vignette = 0.28f
            )
        ),
        DuskPreset(
            id = "cine_800t",
            name = "CINE 800T",
            description = "Tungsten night motion-picture aesthetic with glowing crimson halation and teal shadows.",
            category = PresetCategory.CINEMATIC,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.06f,
                contrast = 0.18f,
                highlights = -0.16f,
                shadows = 0.14f,
                temperature = -0.26f,
                tint = 0.06f,
                saturation = 0.04f,
                vibrance = 0.16f,
                halation = 0.42f,
                bloom = 0.24f,
                grain = 0.30f,
                vignette = 0.28f,
                shadowsWheel = ColorWheelValue(hue = 194f, saturation = 0.30f),
                highlightsWheel = ColorWheelValue(hue = 24f, saturation = 0.22f)
            )
        ),
        DuskPreset(
            id = "pro_400h",
            name = "PRO 400H",
            description = "Airy daylight emulsion with cool mint-cyan shadows and luminous soft pastel latitude.",
            category = PresetCategory.FILM,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.24f,
                contrast = -0.10f,
                highlights = -0.28f,
                shadows = 0.30f,
                temperature = -0.10f,
                tint = -0.10f,
                saturation = -0.12f,
                vibrance = 0.10f,
                fade = 0.10f,
                grain = 0.16f,
                shadowsWheel = ColorWheelValue(hue = 172f, saturation = 0.18f),
                highlightsWheel = ColorWheelValue(hue = 44f, saturation = 0.10f)
            )
        ),
        DuskPreset(
            id = "trix_400",
            name = "TRI-X 400",
            description = "Classic photojournalist monochrome with crisp punchy contrast and authentic silver grain.",
            category = PresetCategory.MONOCHROME,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                exposure = 0.02f,
                contrast = 0.36f,
                highlights = 0.08f,
                shadows = -0.18f,
                whites = 0.16f,
                blacks = -0.20f,
                bwFilter = "ORANGE",
                clarity = 0.26f,
                grain = 0.44f,
                vignette = 0.22f
            )
        ),
        DuskPreset(
            id = "gold_200",
            name = "GOLD 200",
            description = "Sunlit nostalgic daylight negative with warm honey midtones and soft vintage blues.",
            category = PresetCategory.WARM,
            isPro = false,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.14f,
                contrast = 0.06f,
                highlights = -0.20f,
                shadows = 0.18f,
                temperature = 0.26f,
                tint = 0.06f,
                saturation = 0.08f,
                vibrance = 0.14f,
                grain = 0.24f,
                fade = 0.08f,
                highlightsWheel = ColorWheelValue(hue = 42f, saturation = 0.22f),
                shadowsWheel = ColorWheelValue(hue = 212f, saturation = 0.10f)
            )
        ),
        DuskPreset(
            id = "superia_400",
            name = "SUPERIA 400",
            description = "Everyday analog film character balancing emerald shadow undertones and gentle rose highlights.",
            category = PresetCategory.FILM,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                contrast = 0.12f,
                highlights = -0.16f,
                shadows = 0.20f,
                temperature = -0.04f,
                tint = -0.14f,
                saturation = 0.02f,
                grain = 0.28f,
                fade = 0.06f,
                shadowsWheel = ColorWheelValue(hue = 152f, saturation = 0.20f),
                highlightsWheel = ColorWheelValue(hue = 342f, saturation = 0.12f)
            )
        ),
        DuskPreset(
            id = "velvia_50",
            name = "VELVIA 50",
            description = "Vivid landscape reversal slide look with sculpted micro-contrast and lush deep greens.",
            category = PresetCategory.LANDSCAPE,
            isPro = true,
            sampleType = 0,
            config = EditConfig(
                exposure = -0.04f,
                contrast = 0.30f,
                highlights = -0.08f,
                shadows = -0.14f,
                saturation = 0.24f,
                vibrance = 0.28f,
                clarity = 0.22f,
                dehaze = 0.18f,
                grain = 0.08f,
                shadowsWheel = ColorWheelValue(hue = 216f, saturation = 0.14f)
            )
        ),
        DuskPreset(
            id = "hp5_plus",
            name = "HP5 PLUS",
            description = "Forgiving street monochrome stock with wide tonal latitude and smooth creamy midtones.",
            category = PresetCategory.MONOCHROME,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.08f,
                contrast = 0.14f,
                highlights = -0.18f,
                shadows = 0.26f,
                bwFilter = "YELLOW",
                fade = 0.10f,
                grain = 0.32f,
                clarity = 0.12f
            )
        ),
        DuskPreset(
            id = "teal_and_orange",
            name = "TEAL & ORANGE",
            description = "Widescreen blockbuster palette separating cool cyan shadows from amber highlights.",
            category = PresetCategory.CINEMATIC,
            isPro = false,
            sampleType = 2,
            config = EditConfig(
                contrast = 0.22f,
                highlights = -0.14f,
                shadows = 0.06f,
                vibrance = 0.22f,
                clarity = 0.14f,
                splitBalance = -0.10f,
                shadowsWheel = ColorWheelValue(hue = 192f, saturation = 0.42f),
                highlightsWheel = ColorWheelValue(hue = 30f, saturation = 0.36f),
                vignette = 0.26f
            )
        ),
        DuskPreset(
            id = "bleach_bypass",
            name = "BLEACH BYPASS",
            description = "Silver-retention cinema grade with gritty steel texture, low saturation, and stark contrast.",
            category = PresetCategory.CINEMATIC,
            isPro = true,
            sampleType = 2,
            config = EditConfig(
                exposure = -0.06f,
                contrast = 0.42f,
                highlights = 0.10f,
                shadows = -0.22f,
                saturation = -0.58f,
                clarity = 0.34f,
                texture = 0.28f,
                grain = 0.34f,
                vignette = 0.32f
            )
        ),
        DuskPreset(
            id = "cross_process",
            name = "CROSS PROCESS",
            description = "Experimental slide-in-negative chemistry with olive-gold highlights and indigo shadows.",
            category = PresetCategory.VINTAGE,
            isPro = true,
            sampleType = 0,
            config = EditConfig(
                contrast = 0.26f,
                saturation = 0.14f,
                tint = -0.16f,
                fade = 0.12f,
                grain = 0.26f,
                shadowsWheel = ColorWheelValue(hue = 228f, saturation = 0.30f),
                highlightsWheel = ColorWheelValue(hue = 68f, saturation = 0.26f)
            )
        ),
        DuskPreset(
            id = "kodachrome_64",
            name = "KODACHROME 64",
            description = "Timeless mid-century editorial slide palette with rich warm reds and crisp dark shadows.",
            category = PresetCategory.VINTAGE,
            isPro = true,
            sampleType = 0,
            config = EditConfig(
                exposure = 0.04f,
                contrast = 0.24f,
                highlights = -0.14f,
                shadows = -0.10f,
                temperature = 0.22f,
                saturation = 0.06f,
                vibrance = 0.16f,
                clarity = 0.14f,
                grain = 0.18f,
                shadowsWheel = ColorWheelValue(hue = 20f, saturation = 0.12f),
                highlightsWheel = ColorWheelValue(hue = 46f, saturation = 0.18f)
            )
        ),
        DuskPreset(
            id = "matte_editorial",
            name = "MATTE EDITORIAL",
            description = "Quiet fashion magazine finish with desaturated neutrals and soft lifted charcoal blacks.",
            category = PresetCategory.MINIMAL,
            isPro = false,
            sampleType = 1,
            config = EditConfig(
                exposure = 0.10f,
                contrast = -0.06f,
                highlights = -0.24f,
                shadows = 0.28f,
                saturation = -0.28f,
                temperature = 0.08f,
                fade = 0.22f,
                softness = 0.10f,
                grain = 0.14f
            )
        )
    )

    data class EditorialCollection(
        val id: String,
        val title: String,
        val subtitle: String,
        val description: String,
        val sampleType: Int,
        val presetIds: List<String>
    )

    data class EditingGuide(
        val id: String,
        val title: String,
        val readTime: String,
        val summary: String,
        val steps: List<String>,
        val recommendedPresetId: String
    )

    val curatedCollections = listOf(
        EditorialCollection(
            id = "col_cinema",
            title = "Cinema & Night",
            subtitle = "CURATED STUDY · 08 LOOKS",
            description = "Iconic tungsten halation, bleach bypass contrast, and widescreen color separation built for night frames.",
            sampleType = 2,
            presetIds = listOf("cine_800t", "teal_and_orange", "bleach_bypass", "tokyo_rain", "amber_tungsten", "cinema_teal", "cinema_warm", "midnight_blue")
        ),
        EditorialCollection(
            id = "col_emulsion",
            title = "Analog Portraits",
            subtitle = "CURATED STUDY · 08 LOOKS",
            description = "Gentle skin-tone roll-off, pastel daylight emulsions, and matte magazine finishes for window-lit portraits.",
            sampleType = 1,
            presetIds = listOf("pro_400h", "portra_400", "matte_editorial", "velvet_rose", "sunlit_linen", "portra_soft", "moody_portrait", "sepia_archive")
        ),
        EditorialCollection(
            id = "col_horizon",
            title = "Classic Film Stocks",
            subtitle = "CURATED STUDY · 08 LOOKS",
            description = "Warm golden negatives, vivid landscape slide tones, and experimental cross-process color chemistry.",
            sampleType = 0,
            presetIds = listOf("kodachrome_64", "velvia_50", "gold_200", "superia_400", "cross_process", "solar_amber", "ektachrome_64", "golden_dusk")
        ),
        EditorialCollection(
            id = "col_mono",
            title = "Silver & Obsidian",
            subtitle = "CURATED STUDY · 06 LOOKS",
            description = "Darkroom-filtered black-and-white tones spanning classic photojournalism, smooth latitude, and obsidian noir.",
            sampleType = 2,
            presetIds = listOf("trix_400", "hp5_plus", "obsidian_bw", "noir_classic", "silver_grain", "chrome_street")
        )
    )

    val editingGuides = listOf(
        EditingGuide(
            id = "guide_curves",
            title = "Shaping Matte Shadows with Tone Curves",
            readTime = "3 min",
            summary = "Raise the black point subtly and add a gentle S-bend to retain crisp midtone separation without crushing shadow detail.",
            steps = listOf(
                "Open the Curves tool and select the Master RGB channel.",
                "Lift the bottom-left control point slightly upward (0.04–0.08) for a soft gelatin print floor.",
                "Pull the quarter-tone point down marginally to restore subject depth.",
                "Pull the top-right highlight point gently down to prevent harsh digital clipping."
            ),
            recommendedPresetId = "portra_400"
        ),
        EditingGuide(
            id = "guide_split_toning",
            title = "Restrained Split Toning at Dusk",
            readTime = "4 min",
            summary = "Color contrast works best when subtle. Cool shadows anchored beneath warm highlights evoke cinematic depth without feeling synthetic.",
            steps = listOf(
                "Switch to Colour → Grade to reveal Shadows, Midtones, and Highlights wheels.",
                "Nudge the Shadows wheel slightly toward slate blue or cyan (10–25% saturation).",
                "Warm the Highlights wheel gently into sand or amber (12–28% saturation).",
                "Keep the Midtones wheel neutral so skin tones and foliage stay believable."
            ),
            recommendedPresetId = "cinema_teal"
        ),
        EditingGuide(
            id = "guide_masks",
            title = "Guiding the Eye with Selective Masks",
            readTime = "3 min",
            summary = "Local exposure adjustments replace heavy global contrast. Subtly darken edges and lift your subject with a feathered brush.",
            steps = listOf(
                "Enter Mask and choose Brush with a wide radius and high feathering (60%+).",
                "Paint softly over your primary subject or bright sky horizon.",
                "Apply +0.25 to +0.50 EV exposure on your subject, or invert the mask to dim the frame.",
                "Toggle Compare to verify the adjustment feels natural and effortless."
            ),
            recommendedPresetId = "moody_portrait"
        )
    )
}
