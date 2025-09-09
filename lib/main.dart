import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() {
  runApp(HaramBlurApp());
}

class HaramBlurApp extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'HaramBlur',
      theme: ThemeData(
        primarySwatch: Colors.blue,
      ),
      home: HomePage(),
    );
  }
}

class HomePage extends StatelessWidget {
  static const platform = MethodChannel('com.example.haramblur/foreground');

  Future<void> startMediaStreamService() async {
    if (!Platform.isAndroid) return;

    try {
      await platform.invokeMethod('startMediaStreamService');
    } on PlatformException catch (e) {
      print("Error starting service: ${e.message}");
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text('HaramBlur')),
      body: Center(
        child: ElevatedButton(
          onPressed: startMediaStreamService,
          child: Text('Start Screen Streaming'),
        ),
      ),
    );
  }
}
