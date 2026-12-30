package com.trousse.convert

import androidx.annotation.StringRes
import com.trousse.R

/** What the units of a category have in common. [id] is stored, so it must never change. */
enum class UnitCategory(val id: String, @param:StringRes val title: Int) {
    LENGTH("length", R.string.units_length),
    MASS("mass", R.string.units_mass),
    TEMPERATURE("temperature", R.string.units_temperature),
    AREA("area", R.string.units_area),
    VOLUME("volume", R.string.units_volume),
    SPEED("speed", R.string.units_speed),
    PRESSURE("pressure", R.string.units_pressure),
    DATA("data", R.string.units_data),
    FUEL("fuel", R.string.units_fuel),
    ;

    val units: List<MeasureUnit> get() = MeasureUnit.entries.filter { it.category == this }

    companion object {
        fun fromId(id: String?): UnitCategory? = entries.find { it.id == id }
    }
}

/** How the values of a unit relate to the base unit of its category. */
sealed interface Scale {
    fun toBase(value: Double): Double
    fun fromBase(base: Double): Double

    /** One unit is [factor] base units, and [zero] is the value at which the base unit is 0. */
    data class Linear(val factor: Double, val zero: Double = 0.0) : Scale {
        override fun toBase(value: Double) = (value - zero) * factor
        override fun fromBase(base: Double) = base / factor + zero
    }

    /** The more of the unit, the less of the base unit. */
    data class Inverse(val dividend: Double) : Scale {
        override fun toBase(value: Double) = dividend / value
        override fun fromBase(base: Double) = dividend / base
    }
}

/** All units, in the order of the list. The names are stored, so they must never change. */
enum class MeasureUnit(
    val category: UnitCategory,
    @param:StringRes val title: Int,
    val symbol: String,
    private val scale: Scale,
) {
    MILLIMETER(UnitCategory.LENGTH, R.string.unit_millimeter, "mm", Scale.Linear(0.001)),
    CENTIMETER(UnitCategory.LENGTH, R.string.unit_centimeter, "cm", Scale.Linear(0.01)),
    METER(UnitCategory.LENGTH, R.string.unit_meter, "m", Scale.Linear(1.0)),
    KILOMETER(UnitCategory.LENGTH, R.string.unit_kilometer, "km", Scale.Linear(1_000.0)),
    INCH(UnitCategory.LENGTH, R.string.unit_inch, "in", Scale.Linear(0.0254)),
    FOOT(UnitCategory.LENGTH, R.string.unit_foot, "ft", Scale.Linear(0.3048)),
    YARD(UnitCategory.LENGTH, R.string.unit_yard, "yd", Scale.Linear(0.9144)),
    MILE(UnitCategory.LENGTH, R.string.unit_mile, "mi", Scale.Linear(1_609.344)),
    NAUTICAL_MILE(UnitCategory.LENGTH, R.string.unit_nautical_mile, "nmi", Scale.Linear(1_852.0)),

    MILLIGRAM(UnitCategory.MASS, R.string.unit_milligram, "mg", Scale.Linear(1e-6)),
    GRAM(UnitCategory.MASS, R.string.unit_gram, "g", Scale.Linear(0.001)),
    KILOGRAM(UnitCategory.MASS, R.string.unit_kilogram, "kg", Scale.Linear(1.0)),
    TONNE(UnitCategory.MASS, R.string.unit_tonne, "t", Scale.Linear(1_000.0)),
    OUNCE(UnitCategory.MASS, R.string.unit_ounce, "oz", Scale.Linear(0.028349523125)),
    POUND(UnitCategory.MASS, R.string.unit_pound, "lb", Scale.Linear(0.45359237)),
    STONE(UnitCategory.MASS, R.string.unit_stone, "st", Scale.Linear(6.35029318)),
    US_TON(UnitCategory.MASS, R.string.unit_us_ton, "US t", Scale.Linear(907.18474)),

    CELSIUS(UnitCategory.TEMPERATURE, R.string.unit_celsius, "°C", Scale.Linear(1.0)),
    FAHRENHEIT(UnitCategory.TEMPERATURE, R.string.unit_fahrenheit, "°F", Scale.Linear(5 / 9.0, zero = 32.0)),
    KELVIN(UnitCategory.TEMPERATURE, R.string.unit_kelvin, "K", Scale.Linear(1.0, zero = 273.15)),

    SQUARE_CENTIMETER(UnitCategory.AREA, R.string.unit_square_centimeter, "cm²", Scale.Linear(1e-4)),
    SQUARE_METER(UnitCategory.AREA, R.string.unit_square_meter, "m²", Scale.Linear(1.0)),
    HECTARE(UnitCategory.AREA, R.string.unit_hectare, "ha", Scale.Linear(1e4)),
    SQUARE_KILOMETER(UnitCategory.AREA, R.string.unit_square_kilometer, "km²", Scale.Linear(1e6)),
    SQUARE_INCH(UnitCategory.AREA, R.string.unit_square_inch, "in²", Scale.Linear(6.4516e-4)),
    SQUARE_FOOT(UnitCategory.AREA, R.string.unit_square_foot, "ft²", Scale.Linear(0.09290304)),
    ACRE(UnitCategory.AREA, R.string.unit_acre, "ac", Scale.Linear(4_046.8564224)),
    SQUARE_MILE(UnitCategory.AREA, R.string.unit_square_mile, "mi²", Scale.Linear(2_589_988.110336)),

    MILLILITER(UnitCategory.VOLUME, R.string.unit_milliliter, "ml", Scale.Linear(0.001)),
    LITER(UnitCategory.VOLUME, R.string.unit_liter, "l", Scale.Linear(1.0)),
    CUBIC_METER(UnitCategory.VOLUME, R.string.unit_cubic_meter, "m³", Scale.Linear(1_000.0)),
    TEASPOON(UnitCategory.VOLUME, R.string.unit_teaspoon, "tsp", Scale.Linear(0.00492892159375)),
    TABLESPOON(UnitCategory.VOLUME, R.string.unit_tablespoon, "tbsp", Scale.Linear(0.01478676478125)),
    FLUID_OUNCE(UnitCategory.VOLUME, R.string.unit_fluid_ounce, "fl oz", Scale.Linear(0.0295735295625)),
    CUP(UnitCategory.VOLUME, R.string.unit_cup, "cup", Scale.Linear(0.2365882365)),
    PINT(UnitCategory.VOLUME, R.string.unit_pint, "pt", Scale.Linear(0.473176473)),
    US_GALLON(UnitCategory.VOLUME, R.string.unit_us_gallon, "US gal", Scale.Linear(3.785411784)),
    UK_GALLON(UnitCategory.VOLUME, R.string.unit_uk_gallon, "UK gal", Scale.Linear(4.54609)),

    METER_PER_SECOND(UnitCategory.SPEED, R.string.unit_meter_per_second, "m/s", Scale.Linear(1.0)),
    KILOMETER_PER_HOUR(UnitCategory.SPEED, R.string.unit_kilometer_per_hour, "km/h", Scale.Linear(1 / 3.6)),
    MILE_PER_HOUR(UnitCategory.SPEED, R.string.unit_mile_per_hour, "mph", Scale.Linear(0.44704)),
    KNOT(UnitCategory.SPEED, R.string.unit_knot, "kn", Scale.Linear(1_852 / 3_600.0)),
    FOOT_PER_SECOND(UnitCategory.SPEED, R.string.unit_foot_per_second, "ft/s", Scale.Linear(0.3048)),

    PASCAL(UnitCategory.PRESSURE, R.string.unit_pascal, "Pa", Scale.Linear(1.0)),
    HECTOPASCAL(UnitCategory.PRESSURE, R.string.unit_hectopascal, "hPa", Scale.Linear(100.0)),
    KILOPASCAL(UnitCategory.PRESSURE, R.string.unit_kilopascal, "kPa", Scale.Linear(1_000.0)),
    BAR(UnitCategory.PRESSURE, R.string.unit_bar, "bar", Scale.Linear(1e5)),
    PSI(UnitCategory.PRESSURE, R.string.unit_psi, "psi", Scale.Linear(6_894.757293168)),
    ATMOSPHERE(UnitCategory.PRESSURE, R.string.unit_atmosphere, "atm", Scale.Linear(101_325.0)),
    MILLIMETER_OF_MERCURY(
        UnitCategory.PRESSURE,
        R.string.unit_millimeter_of_mercury,
        "mmHg",
        Scale.Linear(133.322387415),
    ),
    INCH_OF_MERCURY(UnitCategory.PRESSURE, R.string.unit_inch_of_mercury, "inHg", Scale.Linear(3_386.388640341)),

    BIT(UnitCategory.DATA, R.string.unit_bit, "bit", Scale.Linear(0.125)),
    BYTE(UnitCategory.DATA, R.string.unit_byte, "B", Scale.Linear(1.0)),
    KILOBYTE(UnitCategory.DATA, R.string.unit_kilobyte, "kB", Scale.Linear(1e3)),
    MEGABYTE(UnitCategory.DATA, R.string.unit_megabyte, "MB", Scale.Linear(1e6)),
    GIGABYTE(UnitCategory.DATA, R.string.unit_gigabyte, "GB", Scale.Linear(1e9)),
    TERABYTE(UnitCategory.DATA, R.string.unit_terabyte, "TB", Scale.Linear(1e12)),
    KIBIBYTE(UnitCategory.DATA, R.string.unit_kibibyte, "KiB", Scale.Linear(1_024.0)),
    MEBIBYTE(UnitCategory.DATA, R.string.unit_mebibyte, "MiB", Scale.Linear(1_048_576.0)),
    GIBIBYTE(UnitCategory.DATA, R.string.unit_gibibyte, "GiB", Scale.Linear(1_073_741_824.0)),
    TEBIBYTE(UnitCategory.DATA, R.string.unit_tebibyte, "TiB", Scale.Linear(1_099_511_627_776.0)),

    LITER_PER_100_KILOMETERS(
        UnitCategory.FUEL,
        R.string.unit_liter_per_100_kilometers,
        "l/100 km",
        Scale.Inverse(100.0),
    ),
    KILOMETER_PER_LITER(UnitCategory.FUEL, R.string.unit_kilometer_per_liter, "km/l", Scale.Linear(1.0)),
    US_MILE_PER_GALLON(
        UnitCategory.FUEL,
        R.string.unit_us_mile_per_gallon,
        "US mpg",
        Scale.Linear(1.609344 / 3.785411784),
    ),
    UK_MILE_PER_GALLON(UnitCategory.FUEL, R.string.unit_uk_mile_per_gallon, "UK mpg", Scale.Linear(1.609344 / 4.54609)),
    ;

    val id: String get() = name.lowercase()

    /** [value] of this unit in the unit [target] of the same category, or null if there is no such value. */
    fun convert(value: Double, target: MeasureUnit): Double? {
        require(category == target.category)
        if (this == target) return value
        return target.scale.fromBase(scale.toBase(value)).takeIf { it.isFinite() }
    }

    companion object {
        fun fromId(id: String?): MeasureUnit? = entries.find { it.id == id }
    }
}
