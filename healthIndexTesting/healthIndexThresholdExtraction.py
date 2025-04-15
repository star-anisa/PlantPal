import sys
import os
from PIL import Image

def calculate_health_index(image_path):
    try:
        with Image.open(image_path) as img:
            img = img.convert('RGB')
            width, height = img.size
            total_pixels = width * height
            
            if total_pixels == 0:
                return 0.0
            
            sum_red = 0
            sum_green = 0
            sum_blue = 0
            
            pixels = list(img.getdata())
            
            for r, g, b in pixels:
                sum_red += r
                sum_green += g
                sum_blue += b
            
            avg_red = sum_red / total_pixels
            avg_green = sum_green / total_pixels
            avg_blue = sum_blue / total_pixels
            
            denominator = avg_green + avg_red - avg_blue
            if denominator == 0:
                return 0.0
            
            return (avg_green - avg_red) / denominator
            
    except Exception as e:
        print(f"Error processing {image_path}: {str(e)}")
        return None

def process_directory(directory, label):
    print(f"\nProcessing {label} images in: {directory}")
    indices = []
    for filename in os.listdir(directory):
        filepath = os.path.join(directory, filename)
        if os.path.isfile(filepath):
            hi = calculate_health_index(filepath)
            if hi is not None:
                print(f"{filename}: {hi:.4f}")
                indices.append(hi)
    return indices

if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("Usage: python health_index.py <healthy_dir> <unhealthy_dir>")
        sys.exit(1)

    healthy_dir, unhealthy_dir = sys.argv[1:3]

    if not all(map(os.path.isdir, [healthy_dir, unhealthy_dir])):
        print("Error: Invalid directory path(s)")
        sys.exit(1)

    healthy_indices = process_directory(healthy_dir, "Healthy")
    unhealthy_indices = process_directory(unhealthy_dir, "Unhealthy")

    if not healthy_indices or not unhealthy_indices:
        print("\nError: No valid images found in one or both directories")
        sys.exit(1)

    avg_healthy = sum(healthy_indices) / len(healthy_indices)
    avg_unhealthy = sum(unhealthy_indices) / len(unhealthy_indices)

    print("\nAnalysis Results:")
    print(f"Healthy Average: {avg_healthy:.4f}")
    print(f"Unhealthy Average: {avg_unhealthy:.4f}")

    midpoint = (avg_healthy + avg_unhealthy) / 2
    difference = abs(avg_healthy - avg_unhealthy)
    buffer = difference * 0.10 
    
    stressed_lower = midpoint - buffer
    stressed_upper = midpoint + buffer

    if avg_healthy > avg_unhealthy:
        healthy_threshold = stressed_upper
        unhealthy_threshold = stressed_lower
        healthy_dir_symbol = ">"
        unhealthy_dir_symbol = "<"
    else:
        healthy_threshold = stressed_lower
        unhealthy_threshold = stressed_upper
        healthy_dir_symbol = "<"
        unhealthy_dir_symbol = ">"

    print("\nNatural Separation Thresholds:")
    print(f"Healthy Range:   {healthy_dir_symbol} {healthy_threshold:.4f}")
    print(f"Stressed Range:  {stressed_lower:.4f} - {stressed_upper:.4f}")
    print(f"Unhealthy Range: {unhealthy_dir_symbol} {unhealthy_threshold:.4f}")

    if avg_healthy < avg_unhealthy:
        print("\nWarning: Healthy average lower than unhealthy average!")