// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto

import fi.espoo.paikkatieto.domain.CodedValue
import fi.espoo.paikkatieto.domain.TableDefinition
import fi.espoo.paikkatieto.writer.GpkgWriter
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.geotools.api.data.DataStoreFinder
import org.geotools.geopkg.GeoPkgDataStoreFactory

class GpkgWriterTest {
    private fun checkIsValidSchema(file: Path, tableDefinition: TableDefinition): Boolean {
        val dataStoreParams =
            mapOf(
                GeoPkgDataStoreFactory.DBTYPE.key to GeoPkgDataStoreFactory.DBTYPE.sample,
                GeoPkgDataStoreFactory.DATABASE.key to file.toString(),
            )
        val dataStore = DataStoreFinder.getDataStore(dataStoreParams)
        val schema = dataStore.getSchema(tableDefinition.layerName)

        return tableDefinition.columns.all { column ->
            /**
             * Ignore viite column here since it is a corner case we support for importing the
             * existing report data and therefore it does not exist in the usual cases.
             */
            if (column.name === "viite") return true
            val type = schema.getType(column.name)
            val descriptor = schema.getDescriptor(column.name)
            (column.kClass == type.binding.kotlin && column.isNullable == descriptor.isNillable)
        }
    }

    @Test
    fun testAndValidateFiles() {
        for (tableDefinition in TableDefinition.entries.toTypedArray()) {
            val file =
                GpkgWriter.write(tableDefinition) {
                    listOf(CodedValue(0, "OPTION 1"), CodedValue(1, "OPTION 2"))
                }
            assertNotNull(file)
            assertTrue(file.exists())
            assertTrue(Files.size(file) > 0)
            val valid = checkIsValidSchema(file, tableDefinition)
            assertTrue(valid)
        }
    }

    @Test
    fun `value lists with codes that are not their positions are read back as value lists`() {
        for (tableDefinition in TableDefinition.entries.toTypedArray()) {
            val file =
                GpkgWriter.write(tableDefinition) {
                    listOf(CodedValue(1, "OPTION 1"), CodedValue(3, "OPTION 2"))
                }
            assertNotNull(file)
            assertTrue(checkIsValidSchema(file, tableDefinition))
        }
    }
}
