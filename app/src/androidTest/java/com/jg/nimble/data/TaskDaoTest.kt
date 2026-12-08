package com.jg.nimble.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: TaskDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.taskDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun listaVemOrdenadaPorDataEHora() = runBlocking {
        dao.insert(Task(title = "Depois", dateTime = 2000))
        dao.insert(Task(title = "Primeiro", dateTime = 1000))

        val titles = dao.observeAll().first().map { it.title }

        assertEquals(listOf("Primeiro", "Depois"), titles)
    }

    @Test
    fun atualizarMarcaComoConcluida() = runBlocking {
        val id = dao.insert(Task(title = "Estudar", dateTime = 1000))
        val task = dao.getById(id)!!

        dao.update(task.copy(done = true))

        assertTrue(dao.getById(id)!!.done)
    }

    @Test
    fun apagarRemoveDoBanco() = runBlocking {
        val id = dao.insert(Task(title = "Apagar", dateTime = 1000))
        val task = dao.getById(id)!!

        dao.delete(task)

        assertNull(dao.getById(id))
    }
}