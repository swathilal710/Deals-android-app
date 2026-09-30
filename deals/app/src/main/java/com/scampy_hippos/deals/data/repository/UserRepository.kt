package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.database.UserDao
import com.scampy_hippos.deals.data.model.User

class UserRepository(private val userDao: UserDao) {

    suspend fun registerUser(user: User): Long {
        return userDao.registerUser(user)
    }

    suspend fun login(email: String, password: String): User? {
        return userDao.login(email, password)
    }
}
