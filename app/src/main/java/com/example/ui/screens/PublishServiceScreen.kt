package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DOMINICAN_CITIES
import com.example.model.PriceUnit
import com.example.model.ServiceCategory
import com.example.ui.components.categoryIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishServiceScreen(
    defaultProviderName: String,
    isPublishing: Boolean,
    onSubmitPublish: (
        providerName: String,
        title: String,
        category: ServiceCategory,
        city: String,
        description: String,
        whatsappDigits: String,
        priceFromDop: Long,
        priceUnit: PriceUnit,
        experienceYears: Long?,
        responseTime: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var providerName by rememberSaveable { mutableStateOf(defaultProviderName) }
    var title by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ServiceCategory.ELECTRICIDAD) }
    var selectedCity by rememberSaveable { mutableStateOf(DOMINICAN_CITIES.first()) }
    var priceText by rememberSaveable { mutableStateOf("1500") }
    var selectedPriceUnit by rememberSaveable { mutableStateOf(PriceUnit.POR_SERVICIO) }
    var whatsappPhone by rememberSaveable { mutableStateOf("") }
    var experienceText by rememberSaveable { mutableStateOf("5") }
    var responseTime by rememberSaveable { mutableStateOf("Responde en 15 min") }
    var description by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showCityDropdown by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Publicar un Servicio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ofrece tus servicios profesionales en República Dominicana y recibe clientes directo en tu WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = providerName,
                        onValueChange = { if (it.length <= 80) providerName = it },
                        label = { Text("Tu nombre o negocio") },
                        placeholder = { Text("Ej. ElectroSoluciones Méndez") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_provider_input")
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Título del servicio") },
                        placeholder = { Text("Ej. Mantenimiento de aires inverter") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_title_input")
                    )

                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(category.shortName) },
                                modifier = Modifier.testTag("publish_cat_${category.key}")
                            )
                        }
                    }

                    Text(
                        text = "Ciudad / Provincia",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Box {
                        OutlinedButton(
                            onClick = { showCityDropdown = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("publish_city_selector"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(selectedCity, modifier = Modifier.weight(1f))
                        }
                        DropdownMenu(
                            expanded = showCityDropdown,
                            onDismissRequest = { showCityDropdown = false }
                        ) {
                            DOMINICAN_CITIES.forEach { city ->
                                DropdownMenuItem(
                                    text = { Text(city) },
                                    onClick = {
                                        selectedCity = city
                                        showCityDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = whatsappPhone,
                        onValueChange = { whatsappPhone = it.filter { ch -> ch.isDigit() || ch == '-' || ch == ' ' }.take(16) },
                        label = { Text("Número de WhatsApp (RD)") },
                        placeholder = { Text("809-555-0199") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_whatsapp_input")
                    )

                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text("Precio inicial en Pesos (RD$)") },
                        placeholder = { Text("1500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_price_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PriceUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = selectedPriceUnit == unit,
                                onClick = { selectedPriceUnit = unit },
                                label = { Text(unit.label.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = experienceText,
                        onValueChange = { experienceText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Años de experiencia (opcional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 600) description = it },
                        label = { Text("Descripción del servicio") },
                        placeholder = { Text("Detalla qué incluye tu servicio, horarios, garantía y zonas que cubres...") },
                        minLines = 3,
                        maxLines = 5,
                        supportingText = { Text("${description.length}/600 caracteres (mínimo 10)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_description_input")
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val cleanProvider = providerName.trim()
                    val cleanTitle = title.trim()
                    val cleanDesc = description.trim()
                    val digits = whatsappPhone.filter { it.isDigit() }
                    val price = priceText.toLongOrNull() ?: 0L
                    val exp = experienceText.toLongOrNull()

                    validationError = when {
                        cleanProvider.length < 2 -> "Ingresa tu nombre o el de tu negocio (mín. 2 caracteres)."
                        cleanTitle.length < 3 -> "Ingresa un título descriptivo (mín. 3 caracteres)."
                        digits.length < 10 -> "Ingresa un número de WhatsApp válido de 10 dígitos (ej. 8095550199)."
                        price !in 100L..1_000_000L -> "Ingresa un precio válido entre RD$100 y RD$1,000,000."
                        cleanDesc.length < 10 -> "Describe tu servicio con al menos 10 caracteres."
                        else -> null
                    }

                    if (validationError == null) {
                        onSubmitPublish(
                            cleanProvider,
                            cleanTitle,
                            selectedCategory,
                            selectedCity,
                            cleanDesc,
                            digits,
                            price,
                            selectedPriceUnit,
                            exp,
                            responseTime
                        )
                    }
                },
                enabled = !isPublishing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_publish_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Publicando...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publicar un Servicio", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
