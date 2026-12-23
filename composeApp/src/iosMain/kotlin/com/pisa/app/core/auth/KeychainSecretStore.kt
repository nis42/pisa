package com.pisa.app.core.auth

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Stores secrets as generic passwords in the iOS Keychain. Items are readable once the device was
 * unlocked after boot (so background refreshes work) and never leave the device: they are excluded
 * from backups and iCloud Keychain.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainSecretStore(
    private val service: String = "com.pisa.app",
) : SecretStore {

    override suspend fun get(key: String): String? = memScoped {
        val query = newDictionary()
        try {
            query.addIdentity(key)
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
            val result = alloc<CFTypeRefVar>()
            if (SecItemCopyMatching(query, result.ptr) != errSecSuccess) return@memScoped null
            // CFBridgingRelease hands the retained result to ARC, so it is released with the NSData.
            val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
        } finally {
            platform.CoreFoundation.CFRelease(query)
        }
    }

    override suspend fun put(key: String, value: String) {
        val data = NSString.create(string = value).dataUsingEncoding(NSUTF8StringEncoding)
            ?: error("Could not encode the secret")
        val query = newDictionary()
        val attributes = newDictionary()
        try {
            query.addIdentity(key)
            val dataRef = CFBridgingRetain(data)
            try {
                CFDictionaryAddValue(attributes, kSecValueData, dataRef)
                // Update if the item exists, otherwise add it.
                val updateStatus = SecItemUpdate(query, attributes)
                if (updateStatus != errSecSuccess) {
                    CFDictionaryAddValue(query, kSecValueData, dataRef)
                    CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                    val addStatus = SecItemAdd(query, null)
                    check(addStatus == errSecSuccess) { "Could not write to the Keychain (status $addStatus)" }
                }
            } finally {
                platform.CoreFoundation.CFRelease(dataRef)
            }
        } finally {
            platform.CoreFoundation.CFRelease(query)
            platform.CoreFoundation.CFRelease(attributes)
        }
    }

    override suspend fun remove(key: String) {
        val query = newDictionary()
        try {
            query.addIdentity(key)
            SecItemDelete(query) // "not found" is fine
        } finally {
            platform.CoreFoundation.CFRelease(query)
        }
    }

    private fun newDictionary(): CFMutableDictionaryRef =
        checkNotNull(
            CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr),
        )

    /** Adds the attributes that identify the item: class, service and account (= key). */
    private fun CFMutableDictionaryRef.addIdentity(key: String) {
        CFDictionaryAddValue(this, kSecClass, kSecClassGenericPassword)
        // A Kotlin String bridges to NSString automatically.
        val serviceRef = CFBridgingRetain(service)
        val accountRef = CFBridgingRetain(key)
        // The dictionary retains what it is given, so our own references are released right away.
        CFDictionaryAddValue(this, kSecAttrService, serviceRef)
        CFDictionaryAddValue(this, kSecAttrAccount, accountRef)
        platform.CoreFoundation.CFRelease(serviceRef)
        platform.CoreFoundation.CFRelease(accountRef)
    }
}
