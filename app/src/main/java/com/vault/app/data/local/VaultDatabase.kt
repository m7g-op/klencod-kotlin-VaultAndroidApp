package com.vault.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [VaultEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao

    companion object {
        fun open(context: Context, dekBytes: ByteArray): VaultDatabase {
            val factory = SupportOpenHelperFactory(dekBytes.copyOf())
            return Room.databaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
                "vault_encrypted.db"
            )
                .openHelperFactory(factory)
                .build()
        }
    }
}
