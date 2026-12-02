package com.example.doodlefrontend.views

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.doodlefrontend.R
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.utils.ToastUtils
import com.example.doodlefrontend.viewmodels.SubmitName
import com.example.doodlefrontend.viewmodels.UIevents


@Composable
fun NameScreen(
    navController: NavController = rememberNavController(),
    viewModel: SubmitName = hiltViewModel()
) {

    var textFieldState = rememberTextFieldState("")

    val SnackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {

        viewModel.events.collect { event ->

            when (event) {

                is UIevents.Sending -> {
                    ToastUtils.show(context, event.message)
                }

                is UIevents.navigateToJoinScreen -> {
                    ToastUtils.show(context, "Profile created!")
                    navController.navigate(Routes.JoinCreateScreen)
                }

                is UIevents.ShowSnackBar -> {
                    Log.d("Called Snack bar", "NameScreen: ${event.name}")
                    ToastUtils.show(context, event.name, Toast.LENGTH_LONG)
                    SnackbarHostState.showSnackbar(event.name)
                }

            }


        }


    }


    DoodleFrontendTheme {

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                SnackbarHost(hostState = SnackbarHostState)
            }) { innerPadding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    15.dp,
                    alignment = Alignment.CenterVertically

                )
            ) {
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "Name",
                        fontFamily = cursiveFont,
                        fontSize = 32.sp,
                        color = Color.Black
                    )
                    Image(
                        painter = painterResource(R.drawable.cursordoodle),
                        contentDescription = "",
                        modifier = Modifier
                            .rotate(270f)
                            .size(50.dp)
                    )

                }
                DoodleTextfield(textFieldState)
                Spacer(Modifier.weight(1f))

                Box(modifier = Modifier.padding(32.dp)) {
                    button(isLoading = isLoading) {

                        viewModel.uploadName(
                            textFieldState.text.toString(),
                        )

                    }
                }


            }

        }

    }

}



